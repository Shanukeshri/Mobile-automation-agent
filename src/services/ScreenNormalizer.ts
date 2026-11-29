import { 
  ActionSelector, 
  AnomalyInfo, 
  AnomalyType, 
  SemanticNode, 
  SemanticScreenState 
} from '../types/assistant';

export interface NormalizationResult {
  hasAnomaly: boolean;
  anomaly: AnomalyInfo | null;
  canAutoDismiss: boolean;
  dismissActionSelector?: ActionSelector;
  requiresUserIntervention: boolean;
  userMessage?: string;
}

export class ScreenNormalizer {
  // Common dismissal regex patterns across standard Android and popular apps
  private static readonly DISMISS_TEXT_PATTERNS = [
    /^(close|dismiss|skip|later|not now|no thanks|cancel|maybe later|got it|continue|agree & continue|done|x)$/i,
    /remind me later/i,
    /don't show again/i,
  ];

  private static readonly PERMISSION_PACKAGES = [
    'com.google.android.permissioncontroller',
    'com.android.permissioncontroller',
    'com.android.packageinstaller',
  ];

  /**
   * Evaluates a screen state for known anomalies, popups, and transient dialogs.
   */
  public static analyze(state: SemanticScreenState): NormalizationResult {
    const pkg = state.packageName.toLowerCase();

    // 1. Check for Android System Permission Dialog
    if (this.PERMISSION_PACKAGES.some(p => pkg.includes(p))) {
      const allowButton = state.interactiveNodes.find(n => 
        n.role === 'Button' && n.text && /allow|while using the app|only this time/i.test(n.text)
      );

      return {
        hasAnomaly: true,
        anomaly: {
          type: 'PERMISSION_DIALOG',
          title: 'System Permission Request',
          message: 'Target application is requesting system permissions',
          dismissButtonSelector: allowButton ? { textRegex: allowButton.text || undefined, role: 'Button' } : undefined,
          isBlocking: true,
        },
        canAutoDismiss: Boolean(allowButton),
        dismissActionSelector: allowButton ? { textRegex: allowButton.text || undefined, role: 'Button' } : undefined,
        requiresUserIntervention: !allowButton,
        userMessage: allowButton ? undefined : 'Permission dialog requires manual approval',
      };
    }

    // 2. Scan nodes for promotional banners, rating dialogs, and update notices
    for (const node of state.interactiveNodes) {
      const text = (node.text || '').toLowerCase();
      const desc = (node.contentDescription || '').toLowerCase();
      const combined = `${text} ${desc}`;

      // Check for Login Prompt
      if (/sign in|log in|enter your password|create account|authenticate/i.test(combined) && node.role === 'EditText') {
        return {
          hasAnomaly: true,
          anomaly: {
            type: 'LOGIN_PROMPT',
            title: 'Authentication Required',
            message: 'Application requires user sign-in',
            isBlocking: true,
          },
          canAutoDismiss: false,
          requiresUserIntervention: true,
          userMessage: 'Please log in to the application to continue.',
        };
      }

      // Check for Rate App Dialog
      if (/rate this app|enjoying the app|give us 5 stars|feedback/i.test(combined)) {
        const dismissBtn = this.findDismissButton(state.interactiveNodes);
        return {
          hasAnomaly: true,
          anomaly: {
            type: 'RATE_US_PROMPT',
            title: 'Rate App Prompt',
            dismissButtonSelector: dismissBtn,
            isBlocking: false,
          },
          canAutoDismiss: Boolean(dismissBtn),
          dismissActionSelector: dismissBtn,
          requiresUserIntervention: !dismissBtn,
          userMessage: dismissBtn ? undefined : 'Please dismiss the rating prompt.',
        };
      }

      // Check for Update Required Dialog
      if (/update available|a new version is available|update required/i.test(combined)) {
        const dismissBtn = this.findDismissButton(state.interactiveNodes);
        return {
          hasAnomaly: true,
          anomaly: {
            type: 'UPDATE_ALERT',
            title: 'App Update Notice',
            dismissButtonSelector: dismissBtn,
            isBlocking: !dismissBtn,
          },
          canAutoDismiss: Boolean(dismissBtn),
          dismissActionSelector: dismissBtn,
          requiresUserIntervention: !dismissBtn,
          userMessage: dismissBtn ? undefined : 'Application requires an update to proceed.',
        };
      }

      // Check for Network Error Prompt
      if (/network error|no internet connection|unable to connect/i.test(combined)) {
        return {
          hasAnomaly: true,
          anomaly: {
            type: 'NETWORK_ERROR',
            title: 'Network Error',
            message: 'Target application is reporting a network connection issue.',
            isBlocking: true,
          },
          canAutoDismiss: false,
          requiresUserIntervention: true,
          userMessage: 'Target app cannot connect to the internet.',
        };
      }
    }

    // 3. Check if there is an intrusive modal/banner with a generic dismiss/close button
    const closeButton = this.findDismissButton(state.interactiveNodes);
    if (closeButton && state.interactiveNodes.length < 8) {
      // Small number of interactive nodes with a close button usually indicates a full-screen promo modal
      return {
        hasAnomaly: true,
        anomaly: {
          type: 'PROMO_BANNER',
          title: 'Promotional Banner / Modal',
          dismissButtonSelector: closeButton,
          isBlocking: false,
        },
        canAutoDismiss: true,
        dismissActionSelector: closeButton,
        requiresUserIntervention: false,
      };
    }

    return {
      hasAnomaly: false,
      anomaly: null,
      canAutoDismiss: false,
      requiresUserIntervention: false,
    };
  }

  /**
   * Finds a close/skip/dismiss button within the interactive nodes.
   */
  public static findDismissButton(nodes: SemanticNode[]): ActionSelector | undefined {
    for (const node of nodes) {
      if (!node.isClickable) continue;

      const text = node.text || '';
      const desc = node.contentDescription || '';
      const resId = (node.resourceId || '').toLowerCase();

      // Check text or description against patterns
      for (const pattern of this.DISMISS_TEXT_PATTERNS) {
        if (pattern.test(text.trim())) {
          return { textRegex: `^${text.trim()}$`, role: node.role };
        }
        if (pattern.test(desc.trim())) {
          return { contentDescRegex: `^${desc.trim()}$`, role: node.role };
        }
      }

      // Check common resource ID names for close buttons
      if (/close|dismiss|cancel|btn_x|btn_close|skip/i.test(resId)) {
        return { resourceId: node.resourceId || undefined };
      }
    }
    return undefined;
  }
}
