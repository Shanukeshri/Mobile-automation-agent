import { 
  ActionSelector, 
  ActionType, 
  SemanticNode, 
  SemanticScreenState, 
  Workflow, 
  WorkflowStep 
} from '../types/assistant';

export interface ExplorationActionRecord {
  stepIndex: number;
  screenBefore: SemanticScreenState;
  actionType: ActionType;
  targetNode?: SemanticNode;
  literalInput?: string;
  screenAfter: SemanticScreenState;
  wasSuccessful: boolean;
}

export interface CompilationOptions {
  packageName: string;
  intent: string;
  title: string;
  description: string;
  parametersMap: Record<string, string>; // e.g. { "black running shoes": "query" }
}

export class WorkflowCompiler {
  /**
   * Generates a robust ActionSelector from a captured SemanticNode,
   * including regexes and fallbacks.
   */
  public static buildSelector(node: SemanticNode): ActionSelector {
    const selector: ActionSelector = {
      role: node.role,
    };

    if (node.resourceId) {
      selector.resourceId = node.resourceId;
    }

    if (node.text && node.text.length > 0) {
      selector.textRegex = `^${escapeRegex(node.text)}$`;
    }

    if (node.contentDescription && node.contentDescription.length > 0) {
      selector.contentDescRegex = `^${escapeRegex(node.contentDescription)}$`;
    }

    // Build alternative fallbacks
    const fallbacks: ActionSelector[] = [];
    if (node.contentDescription && selector.resourceId) {
      fallbacks.push({ contentDescRegex: `^${escapeRegex(node.contentDescription)}$`, role: node.role });
    }
    if (node.text && selector.resourceId) {
      fallbacks.push({ textRegex: `^${escapeRegex(node.text)}$`, role: node.role });
    }
    if (node.accessibilityPath) {
      fallbacks.push({ path: node.accessibilityPath, role: node.role });
    }

    if (fallbacks.length > 0) {
      selector.fallbacks = fallbacks;
    }

    return selector;
  }

  /**
   * Prunes cycles and undo actions from an exploration trace.
   * If an action was followed by GLOBAL_BACK, both the action and the back are pruned.
   */
  public static pruneTrace(records: ExplorationActionRecord[]): ExplorationActionRecord[] {
    const clean: ExplorationActionRecord[] = [];

    for (let i = 0; i < records.length; i++) {
      const current = records[i];
      if (!current.wasSuccessful) continue;

      // If next action is GLOBAL_BACK to the state before current, skip both
      if (
        i + 1 < records.length &&
        records[i + 1].actionType === 'GLOBAL_BACK' &&
        records[i + 1].screenAfter.screenSignature === current.screenBefore.screenSignature
      ) {
        // Skip current and next
        i++;
        continue;
      }

      clean.push(current);
    }

    return clean;
  }

  /**
   * Compiles recorded exploration traces into a clean, parameterized, reusable Workflow.
   */
  public static compile(
    records: ExplorationActionRecord[],
    options: CompilationOptions
  ): Workflow {
    const pruned = this.pruneTrace(records);
    const compiledSteps: WorkflowStep[] = [];
    const detectedParams: Set<string> = new Set();

    pruned.forEach((rec, idx) => {
      let payload = rec.literalInput;

      // Parameterize input if it matches any user parameter
      if (payload) {
        for (const [literalVal, paramKey] of Object.entries(options.parametersMap)) {
          if (payload.toLowerCase().includes(literalVal.toLowerCase())) {
            payload = `$${paramKey}`;
            detectedParams.add(paramKey);
          }
        }
      }

      const stepSelector = rec.targetNode ? this.buildSelector(rec.targetNode) : undefined;

      const step: WorkflowStep = {
        id: `step_${idx + 1}`,
        name: generateStepName(rec.actionType, rec.targetNode, payload),
        preconditions: {
          packageName: options.packageName,
          expectedSelectors: stepSelector ? [stepSelector] : [],
        },
        action: {
          type: rec.actionType,
          selector: stepSelector,
          payload,
          timeoutMs: 5000,
        },
        expectedResult: {
          expectedStateSignature: rec.screenAfter.screenSignature,
        },
        recovery: {
          maxRetries: 2,
          alternativeSelectors: stepSelector?.fallbacks,
          onFailure: 'RETRY_NORMALIZE',
        },
      };

      compiledSteps.push(step);
    });

    return {
      id: `wf_${options.intent.replace(/[^a-zA-Z0-9_]/g, '_')}_v1`,
      packageName: options.packageName,
      intent: options.intent,
      title: options.title,
      description: options.description,
      parameters: Array.from(detectedParams),
      version: 1,
      confidence: 1.0,
      successCount: 1,
      failureCount: 0,
      steps: compiledSteps,
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };
  }
}

function escapeRegex(str: string): string {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function generateStepName(type: ActionType, node?: SemanticNode, payload?: string): string {
  switch (type) {
    case 'LAUNCH_APP':
      return 'Launch application';
    case 'CLICK':
      return `Click ${node?.text || node?.contentDescription || node?.role || 'element'}`;
    case 'TYPE_TEXT':
      return `Type "${payload || ''}" into ${node?.contentDescription || 'text field'}`;
    case 'CLEAR_TEXT':
      return 'Clear input field';
    case 'SCROLL_DOWN':
      return 'Scroll down to find element';
    case 'SCROLL_UP':
      return 'Scroll up';
    case 'GLOBAL_BACK':
      return 'Navigate back';
    case 'DISMISS_OVERLAY':
      return 'Dismiss unexpected overlay';
    case 'VERIFY_STATE':
      return 'Verify expected result';
    default:
      return `Execute ${type}`;
  }
}
