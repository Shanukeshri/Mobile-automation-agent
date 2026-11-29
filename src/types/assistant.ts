/**
 * Offline AI Smartphone Assistant (TVA) Type Definitions
 */

export interface SemanticBounds {
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export interface SemanticNode {
  id: string;
  resourceId: string | null;
  className: string;
  role: 'Button' | 'EditText' | 'TextView' | 'ImageView' | 'CheckBox' | 'Switch' | 'ViewGroup' | 'Other';
  text: string | null;
  contentDescription: string | null;
  bounds: SemanticBounds;
  isClickable: boolean;
  isEditable: boolean;
  isScrollable: boolean;
  isVisibleToUser: boolean;
  isEnabled: boolean;
  childrenCount: number;
  accessibilityPath: string;
}

export type AnomalyType = 
  | 'PERMISSION_DIALOG'
  | 'PROMO_BANNER'
  | 'RATE_US_PROMPT'
  | 'UPDATE_ALERT'
  | 'LOGIN_PROMPT'
  | 'NETWORK_ERROR'
  | 'UNKNOWN';

export interface AnomalyInfo {
  type: AnomalyType;
  title?: string;
  message?: string;
  dismissButtonSelector?: ActionSelector;
  isBlocking: boolean;
}

export interface SemanticScreenState {
  packageName: string;
  activityName: string | null;
  screenSignature: string;
  interactiveNodes: SemanticNode[];
  detectedAnomaly: AnomalyInfo | null;
  timestamp: number;
}

export type ActionType = 
  | 'LAUNCH_APP'
  | 'CLICK'
  | 'TYPE_TEXT'
  | 'CLEAR_TEXT'
  | 'SCROLL_DOWN'
  | 'SCROLL_UP'
  | 'GLOBAL_BACK'
  | 'GLOBAL_HOME'
  | 'WAIT_FOR_ELEMENT'
  | 'DISMISS_OVERLAY'
  | 'VERIFY_STATE';

export interface ActionSelector {
  resourceId?: string;
  resourceIdRegex?: string;
  textRegex?: string;
  contentDescRegex?: string;
  role?: string;
  path?: string;
  fallbacks?: ActionSelector[];
}

export interface RecoveryPolicy {
  maxRetries: number;
  alternativeSelectors?: ActionSelector[];
  onFailure: 'ABORT' | 'ASK_USER' | 'RETRY_NORMALIZE';
}

export interface WorkflowStep {
  id: string;
  name: string;
  preconditions: {
    packageName?: string;
    expectedSelectors?: ActionSelector[];
  };
  action: {
    type: ActionType;
    selector?: ActionSelector;
    payload?: string; // Parameter key like "$query" or literal text
    timeoutMs?: number;
  };
  expectedResult: {
    targetElement?: ActionSelector;
    expectedStateSignature?: string;
  };
  recovery: RecoveryPolicy;
}

export interface Workflow {
  id: string;
  packageName: string;
  intent: string; // e.g. "amazon.add_product_to_cart"
  title: string;
  description: string;
  parameters: string[]; // e.g. ["query"]
  version: number;
  confidence: number; // 0.0 to 1.0
  successCount: number;
  failureCount: number;
  steps: WorkflowStep[];
  reusableSubWorkflows?: string[];
  createdAt: number;
  updatedAt: number;
}

export type AssistantExecutionStatus = 
  | 'IDLE'
  | 'UNDERSTANDING_INTENT'
  | 'DISPATCHING_WORKFLOW'
  | 'RUNNING'
  | 'NORMALIZING_SCREEN'
  | 'RECOVERING'
  | 'WAITING_FOR_USER'
  | 'COMPLETED'
  | 'FAILED';

export type FloatingBorderColor = 
  | 'BLUE'          // Agent actively working
  | 'PULSING_BLUE'  // Waiting on UI readiness
  | 'AMBER'         // Recovering from unexpected state
  | 'ORANGE'        // User intervention required
  | 'GREEN'         // Task completed
  | 'RED';          // Execution error

export interface ExecutionLogEntry {
  id: string;
  timestamp: number;
  stepId?: string;
  stepName?: string;
  message: string;
  level: 'INFO' | 'WARN' | 'ERROR' | 'SUCCESS';
  stateSignature?: string;
  matchedSelector?: string;
  recoveryNote?: string;
}

export interface ExecutionTrace {
  id: string;
  userQuery: string;
  workflowId?: string;
  packageName?: string;
  status: AssistantExecutionStatus;
  startTime: number;
  endTime?: number;
  currentStepIndex: number;
  totalSteps: number;
  logs: ExecutionLogEntry[];
}

export interface StructuredIntent {
  packageName: string;
  intent: string;
  actionSummary: string;
  parameters: Record<string, string>;
  requiresConfirmation: boolean;
  confidence: number;
}
