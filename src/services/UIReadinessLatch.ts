import { ActionSelector, SemanticNode, SemanticScreenState } from '../types/assistant';

export interface ReadinessResult {
  isReady: boolean;
  matchedNode: SemanticNode | null;
  reason?: string;
}

export class UIReadinessLatch {
  private static cleanPattern(pattern: string): string {
    return pattern.replace(/^\(\?i\)/i, '');
  }

  /**
   * Matches a node against an ActionSelector using multi-strategy evaluation.
   */
  public static matchNode(node: SemanticNode, selector: ActionSelector): boolean {
    // 1. Exact or Regex Resource ID match
    if (selector.resourceId && node.resourceId === selector.resourceId) {
      return true;
    }
    if (selector.resourceIdRegex && node.resourceId) {
      try {
        if (new RegExp(this.cleanPattern(selector.resourceIdRegex), 'i').test(node.resourceId)) {
          return true;
        }
      } catch (_) {}
    }

    // 2. Text Regex match
    if (selector.textRegex && node.text) {
      try {
        if (new RegExp(this.cleanPattern(selector.textRegex), 'i').test(node.text)) {
          return true;
        }
      } catch (_) {}
    }

    // 3. Content Description Regex match
    if (selector.contentDescRegex && node.contentDescription) {
      try {
        if (new RegExp(this.cleanPattern(selector.contentDescRegex), 'i').test(node.contentDescription)) {
          return true;
        }
      } catch (_) {}
    }

    // 4. Role match combined with text or desc substring
    if (selector.role && node.role === selector.role) {
      if (!selector.textRegex && !selector.contentDescRegex && !selector.resourceId) {
        return true;
      }
    }

    // 5. Evaluate fallbacks if present
    if (selector.fallbacks && selector.fallbacks.length > 0) {
      for (const fallback of selector.fallbacks) {
        if (this.matchNode(node, fallback)) {
          return true;
        }
      }
    }

    return false;
  }

  /**
   * Finds the best matching interactive node in the screen state.
   */
  public static findNode(state: SemanticScreenState, selector: ActionSelector): SemanticNode | null {
    // Primary pass: look for clickable/editable nodes first
    const primaryMatches = state.interactiveNodes.filter(n => this.matchNode(n, selector));
    if (primaryMatches.length > 0) {
      // Prioritize clickable/editable nodes
      const interactive = primaryMatches.find(n => n.isClickable || n.isEditable);
      return interactive || primaryMatches[0];
    }
    return null;
  }

  /**
   * Verifies that the screen is ready for interaction with the specified target selector.
   */
  public static verifyReadiness(
    state: SemanticScreenState,
    targetSelector?: ActionSelector,
    expectedPackageName?: string
  ): ReadinessResult {
    // 1. Verify package matches if specified
    if (expectedPackageName && state.packageName !== expectedPackageName) {
      return {
        isReady: false,
        matchedNode: null,
        reason: `Wrong package in foreground: expected ${expectedPackageName}, got ${state.packageName}`,
      };
    }

    // 2. If no specific selector required, check if screen has interactive nodes
    if (!targetSelector) {
      if (state.interactiveNodes.length === 0) {
        return {
          isReady: false,
          matchedNode: null,
          reason: 'Screen has no interactive nodes yet (loading state)',
        };
      }
      return { isReady: true, matchedNode: null };
    }

    // 3. Find target node
    const matched = this.findNode(state, targetSelector);
    if (!matched) {
      return {
        isReady: false,
        matchedNode: null,
        reason: `Target element not found on screen matching selector: ${JSON.stringify(targetSelector)}`,
      };
    }

    // 4. Verify node state
    if (!matched.isVisibleToUser) {
      return {
        isReady: false,
        matchedNode: matched,
        reason: `Target element ${matched.id} is present but not visible to user`,
      };
    }

    if (!matched.isEnabled) {
      return {
        isReady: false,
        matchedNode: matched,
        reason: `Target element ${matched.id} is disabled`,
      };
    }

    return {
      isReady: true,
      matchedNode: matched,
    };
  }
}
