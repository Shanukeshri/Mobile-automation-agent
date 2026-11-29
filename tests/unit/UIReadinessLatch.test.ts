import { UIReadinessLatch } from '../../src/services/UIReadinessLatch';
import { SemanticNode, SemanticScreenState } from '../../src/types/assistant';

describe('UIReadinessLatch', () => {
  const mockNode: SemanticNode = {
    id: 'com.amazon.mShop:id/rs_search_src_text',
    resourceId: 'com.amazon.mShop:id/rs_search_src_text',
    className: 'android.widget.EditText',
    role: 'EditText',
    text: 'Search Amazon',
    contentDescription: 'Search field',
    bounds: { left: 40, top: 100, right: 1040, bottom: 200 },
    isClickable: true,
    isEditable: true,
    isScrollable: false,
    isVisibleToUser: true,
    isEnabled: true,
    childrenCount: 0,
    accessibilityPath: '0.1',
  };

  const mockScreen: SemanticScreenState = {
    packageName: 'com.amazon.mShop.android.shopping',
    activityName: 'MainActivity',
    screenSignature: 'sig_main',
    interactiveNodes: [mockNode],
    detectedAnomaly: null,
    timestamp: Date.now(),
  };

  it('matches node using regex on resourceId or text', () => {
    expect(UIReadinessLatch.matchNode(mockNode, { resourceIdRegex: '.*search_src_text.*' })).toBe(true);
    expect(UIReadinessLatch.matchNode(mockNode, { textRegex: '.*Search.*' })).toBe(true);
    expect(UIReadinessLatch.matchNode(mockNode, { role: 'EditText' })).toBe(true);
    expect(UIReadinessLatch.matchNode(mockNode, { textRegex: '^InvalidNonExistent$' })).toBe(false);
  });

  it('verifies screen readiness when target element is visible and enabled', () => {
    const result = UIReadinessLatch.verifyReadiness(
      mockScreen,
      { resourceId: 'com.amazon.mShop:id/rs_search_src_text' },
      'com.amazon.mShop.android.shopping'
    );
    expect(result.isReady).toBe(true);
    expect(result.matchedNode).toBeDefined();
    expect(result.matchedNode?.id).toBe(mockNode.id);
  });

  it('fails readiness when foreground package does not match expected package', () => {
    const result = UIReadinessLatch.verifyReadiness(
      mockScreen,
      { resourceId: 'com.amazon.mShop:id/rs_search_src_text' },
      'com.google.android.youtube'
    );
    expect(result.isReady).toBe(false);
    expect(result.reason).toContain('Wrong package in foreground');
  });

  it('fails readiness when target element is disabled', () => {
    const disabledScreen: SemanticScreenState = {
      ...mockScreen,
      interactiveNodes: [{ ...mockNode, isEnabled: false }],
    };
    const result = UIReadinessLatch.verifyReadiness(
      disabledScreen,
      { resourceId: 'com.amazon.mShop:id/rs_search_src_text' }
    );
    expect(result.isReady).toBe(false);
    expect(result.reason).toContain('is disabled');
  });
});
