import { 
  ActionSelector, 
  ActionType, 
  AssistantExecutionStatus, 
  ExecutionLogEntry, 
  ExecutionTrace, 
  FloatingBorderColor, 
  SemanticNode, 
  SemanticScreenState, 
  Workflow, 
  WorkflowStep 
} from '../types/assistant';
import { ScreenNormalizer } from './ScreenNormalizer';
import { UIReadinessLatch } from './UIReadinessLatch';

export interface ActionDriver {
  getCurrentScreenState: () => Promise<SemanticScreenState>;
  launchApp: (packageName: string) => Promise<boolean>;
  performClick: (node: SemanticNode) => Promise<boolean>;
  typeText: (node: SemanticNode, text: string) => Promise<boolean>;
  clearText: (node: SemanticNode) => Promise<boolean>;
  scroll: (direction: 'UP' | 'DOWN') => Promise<boolean>;
  globalBack: () => Promise<boolean>;
  setFloatingBorderColor: (color: FloatingBorderColor) => void;
  updateOverlayStatus: (taskText: string, progress: number) => void;
}

export class WorkflowEngine {
  private driver: ActionDriver;
  private trace: ExecutionTrace;
  private isPaused: boolean = false;
  private isStopped: boolean = false;

  constructor(driver: ActionDriver, userQuery: string) {
    this.driver = driver;
    this.trace = {
      id: `trace_${Date.now()}`,
      userQuery,
      status: 'IDLE',
      startTime: Date.now(),
      currentStepIndex: 0,
      totalSteps: 0,
      logs: [],
    };
  }

  public getTrace(): ExecutionTrace {
    return this.trace;
  }

  public pause(): void {
    this.isPaused = true;
    this.addLog('WARN', 'Workflow paused by user');
  }

  public resume(): void {
    this.isPaused = false;
    this.addLog('INFO', 'Workflow resumed');
  }

  public stop(): void {
    this.isStopped = true;
    this.trace.status = 'FAILED';
    this.addLog('ERROR', 'Workflow stopped by user');
    this.driver.setFloatingBorderColor('RED');
  }

  private addLog(
    level: ExecutionLogEntry['level'], 
    message: string, 
    stepId?: string, 
    stepName?: string,
    stateSignature?: string,
    matchedSelector?: string
  ): void {
    const entry: ExecutionLogEntry = {
      id: `log_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
      timestamp: Date.now(),
      level,
      message,
      stepId,
      stepName,
      stateSignature,
      matchedSelector,
    };
    this.trace.logs.push(entry);
  }

  /**
   * Executes a complete workflow with parameter substitution and recovery
   */
  public async executeWorkflow(
    workflow: Workflow,
    params: Record<string, string> = {}
  ): Promise<boolean> {
    this.trace.workflowId = workflow.id;
    this.trace.packageName = workflow.packageName;
    this.trace.totalSteps = workflow.steps.length;
    this.trace.status = 'RUNNING';

    this.driver.setFloatingBorderColor('BLUE');
    this.addLog('INFO', `Starting workflow: ${workflow.title} for ${workflow.packageName}`);

    for (let i = 0; i < workflow.steps.length; i++) {
      if (this.isStopped) return false;

      while (this.isPaused) {
        await delay(500);
        if (this.isStopped) return false;
      }

      this.trace.currentStepIndex = i + 1;
      const step = workflow.steps[i];
      const progress = Math.round(((i + 1) / workflow.steps.length) * 100);
      this.driver.updateOverlayStatus(step.name, progress);

      this.addLog('INFO', `[Step ${i + 1}/${workflow.steps.length}] ${step.name}`, step.id, step.name);

      const success = await this.executeStepWithRecovery(step, workflow.packageName, params);
      if (!success) {
        this.trace.status = 'FAILED';
        this.trace.endTime = Date.now();
        this.driver.setFloatingBorderColor('RED');
        this.addLog('ERROR', `Step failed: ${step.name}`, step.id, step.name);
        return false;
      }
    }

    this.trace.status = 'COMPLETED';
    this.trace.endTime = Date.now();
    this.driver.setFloatingBorderColor('GREEN');
    this.driver.updateOverlayStatus('Task completed.', 100);
    this.addLog('SUCCESS', 'All workflow steps completed successfully!');
    return true;
  }

  /**
   * Executes a single workflow step with readiness latching, screen normalization, and recovery
   */
  private async executeStepWithRecovery(
    step: WorkflowStep,
    packageName: string,
    params: Record<string, string>
  ): Promise<boolean> {
    const maxRetries = step.recovery.maxRetries || 2;
    let attempt = 0;

    while (attempt <= maxRetries) {
      if (this.isStopped) return false;

      // 1. Get current screen state
      let screenState = await this.driver.getCurrentScreenState();

      // 2. Screen Normalization: Check for intrusive overlays or banners
      const normResult = ScreenNormalizer.analyze(screenState);
      if (normResult.hasAnomaly) {
        this.addLog(
          'WARN', 
          `Anomaly detected: ${normResult.anomaly?.type} - ${normResult.anomaly?.title}`,
          step.id,
          step.name,
          screenState.screenSignature
        );

        if (normResult.canAutoDismiss && normResult.dismissActionSelector) {
          this.driver.setFloatingBorderColor('AMBER');
          this.addLog('INFO', 'Attempting auto-dismissal of overlay...', step.id, step.name);
          const dismissNode = UIReadinessLatch.findNode(screenState, normResult.dismissActionSelector);
          if (dismissNode) {
            await this.driver.performClick(dismissNode);
            await delay(800);
            screenState = await this.driver.getCurrentScreenState();
          }
        } else if (normResult.requiresUserIntervention) {
          this.driver.setFloatingBorderColor('ORANGE');
          this.trace.status = 'WAITING_FOR_USER';
          this.addLog('WARN', `User intervention required: ${normResult.userMessage}`, step.id, step.name);
          return false;
        }
      }

      // 3. Handle LAUNCH_APP special action
      if (step.action.type === 'LAUNCH_APP') {
        const launched = await this.driver.launchApp(packageName);
        if (launched) {
          await delay(1200); // Wait for activity transition
          return true;
        }
        attempt++;
        continue;
      }

      // 4. Verify UI Readiness for target action
      this.driver.setFloatingBorderColor('PULSING_BLUE');
      const selector = step.action.selector;
      const readiness = UIReadinessLatch.verifyReadiness(screenState, selector, packageName);

      if (!readiness.isReady) {
        this.addLog(
          'WARN', 
          `Readiness latch failed (attempt ${attempt + 1}/${maxRetries + 1}): ${readiness.reason}`,
          step.id,
          step.name,
          screenState.screenSignature
        );

        // Attempt recovery via alternative selectors if available
        if (step.recovery.alternativeSelectors && step.recovery.alternativeSelectors.length > 0) {
          this.driver.setFloatingBorderColor('AMBER');
          for (const altSelector of step.recovery.alternativeSelectors) {
            const altNode = UIReadinessLatch.findNode(screenState, altSelector);
            if (altNode && altNode.isVisibleToUser && altNode.isEnabled) {
              this.addLog('INFO', `Found match using alternative selector: ${JSON.stringify(altSelector)}`, step.id, step.name);
              const actionSuccess = await this.dispatchAction(step.action.type, altNode, step.action.payload, params);
              if (actionSuccess) {
                this.driver.setFloatingBorderColor('BLUE');
                return true;
              }
            }
          }
        }

        attempt++;
        await delay(1000); // Polling delay
        continue;
      }

      // 5. Readiness verified - dispatch action
      this.driver.setFloatingBorderColor('BLUE');
      const targetNode = readiness.matchedNode;
      const actionSuccess = await this.dispatchAction(step.action.type, targetNode, step.action.payload, params);

      if (actionSuccess) {
        await delay(600); // Wait for UI transition
        return true;
      }

      attempt++;
      this.driver.setFloatingBorderColor('AMBER');
      await delay(800);
    }

    return false;
  }

  /**
   * Dispatches the concrete action to the driver
   */
  private async dispatchAction(
    type: ActionType,
    node: SemanticNode | null,
    rawPayload?: string,
    params: Record<string, string> = {}
  ): Promise<boolean> {
    // Resolve payload parameters (e.g. "$query" -> "black running shoes")
    let payload = rawPayload;
    if (payload && payload.startsWith('$')) {
      const paramKey = payload.substring(1);
      payload = params[paramKey] || payload;
    }

    switch (type) {
      case 'CLICK':
        if (!node) return false;
        return await this.driver.performClick(node);

      case 'TYPE_TEXT':
        if (!node || !payload) return false;
        return await this.driver.typeText(node, payload);

      case 'CLEAR_TEXT':
        if (!node) return false;
        return await this.driver.clearText(node);

      case 'SCROLL_DOWN':
        return await this.driver.scroll('DOWN');

      case 'SCROLL_UP':
        return await this.driver.scroll('UP');

      case 'GLOBAL_BACK':
        return await this.driver.globalBack();

      case 'VERIFY_STATE':
        return true; // Already verified by readiness latch

      default:
        return false;
    }
  }
}

function delay(ms: number): Promise<void> {
  return new Promise(resolve => setTimeout(resolve, ms));
}
