import { SemanticBounds, SemanticNode, SemanticScreenState } from '../types/assistant';

/**
 * Raw Accessibility Node representation as delivered by Android AccessibilityService via JNI / JSON
 */
export interface RawA11yNode {
  className?: string;
  resourceId?: string;
  packageName?: string;
  text?: string;
  contentDescription?: string;
  bounds?: { left: number; top: number; right: number; bottom: number };
  isClickable?: boolean;
  isEditable?: boolean;
  isScrollable?: boolean;
  isVisibleToUser?: boolean;
  isEnabled?: boolean;
  children?: RawA11yNode[];
}

export class HierarchyFlattener {
  /**
   * Determine semantic role from class name and attributes
   */
  public static mapRole(className: string = '', isEditable: boolean = false): SemanticNode['role'] {
    const lower = className.toLowerCase();
    if (isEditable || lower.includes('edittext')) return 'EditText';
    if (lower.includes('button')) return 'Button';
    if (lower.includes('checkbox')) return 'CheckBox';
    if (lower.includes('switch') || lower.includes('toggle')) return 'Switch';
    if (lower.includes('imageview') || lower.includes('image')) return 'ImageView';
    if (lower.includes('textview')) return 'TextView';
    if (lower.includes('layout') || lower.includes('viewgroup') || lower.includes('recyclerview')) return 'ViewGroup';
    return 'Other';
  }

  /**
   * Flattens and prunes a raw accessibility tree into semantic interactive nodes.
   * Strips invisible or non-functional structural layout nodes.
   */
  public static flattenTree(
    root: RawA11yNode,
    currentPath: string = '0',
    interactiveOnly: boolean = true
  ): SemanticNode[] {
    const result: SemanticNode[] = [];
    if (!root) return result;

    const bounds: SemanticBounds = root.bounds || { left: 0, top: 0, right: 0, bottom: 0 };
    const width = bounds.right - bounds.left;
    const height = bounds.bottom - bounds.top;

    // Filter out zero-area or explicitly invisible nodes
    const isVisible = root.isVisibleToUser !== false && width > 0 && height > 0;
    const hasMeaningfulText = Boolean(
      (root.text && root.text.trim().length > 0) ||
      (root.contentDescription && root.contentDescription.trim().length > 0)
    );
    const isInteractive = Boolean(root.isClickable || root.isEditable || root.isScrollable);

    // Keep node if it's interactive, or has text/description, or if interactiveOnly is false
    const shouldKeep = isVisible && (!interactiveOnly || isInteractive || hasMeaningfulText);

    if (shouldKeep) {
      const role = this.mapRole(root.className, Boolean(root.isEditable));
      const nodeId = root.resourceId 
        ? root.resourceId 
        : `node_${currentPath}_${role.toLowerCase()}`;

      result.push({
        id: nodeId,
        resourceId: root.resourceId || null,
        className: root.className || 'android.view.View',
        role,
        text: root.text ? root.text.trim() : null,
        contentDescription: root.contentDescription ? root.contentDescription.trim() : null,
        bounds,
        isClickable: Boolean(root.isClickable),
        isEditable: Boolean(root.isEditable),
        isScrollable: Boolean(root.isScrollable),
        isVisibleToUser: isVisible,
        isEnabled: root.isEnabled !== false,
        childrenCount: root.children ? root.children.length : 0,
        accessibilityPath: currentPath,
      });
    }

    if (root.children && Array.isArray(root.children)) {
      root.children.forEach((child, index) => {
        const childPath = `${currentPath}.${index}`;
        const childNodes = this.flattenTree(child, childPath, interactiveOnly);
        result.push(...childNodes);
      });
    }

    return result;
  }

  /**
   * Generates a deterministic signature representing the UI layout structure.
   * Used to recognize identical or familiar screens without screenshot hashing.
   */
  public static generateScreenSignature(nodes: SemanticNode[], packageName: string): string {
    const keyTokens: string[] = [packageName];
    for (const node of nodes) {
      if (node.resourceId) {
        keyTokens.push(node.resourceId);
      } else if (node.contentDescription) {
        keyTokens.push(`desc:${node.contentDescription.substring(0, 20)}`);
      } else if (node.text && node.isClickable) {
        keyTokens.push(`btn:${node.text.substring(0, 20)}`);
      }
    }

    // Simple deterministic string hash
    const combined = keyTokens.sort().join('|');
    let hash = 0;
    for (let i = 0; i < combined.length; i++) {
      hash = ((hash << 5) - hash) + combined.charCodeAt(i);
      hash |= 0; // Convert to 32bit integer
    }
    return `sig_${Math.abs(hash).toString(16)}`;
  }

  /**
   * Builds the complete SemanticScreenState from raw Android Accessibility Tree
   */
  public static parseScreen(
    rawRoot: RawA11yNode,
    packageName: string,
    activityName: string | null = null
  ): SemanticScreenState {
    const interactiveNodes = this.flattenTree(rawRoot, '0', true);
    const screenSignature = this.generateScreenSignature(interactiveNodes, packageName);

    return {
      packageName,
      activityName,
      screenSignature,
      interactiveNodes,
      detectedAnomaly: null, // Will be populated by ScreenNormalizer
      timestamp: Date.now(),
    };
  }
}
