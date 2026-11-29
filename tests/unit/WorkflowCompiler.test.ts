import { ExplorationActionRecord, WorkflowCompiler } from '../../src/services/WorkflowCompiler';
import { SemanticScreenState } from '../../src/types/assistant';

describe('WorkflowCompiler', () => {
  const dummyScreen = (sig: string): SemanticScreenState => ({
    packageName: 'com.amazon.mShop.android.shopping',
    activityName: 'Activity',
    screenSignature: sig,
    interactiveNodes: [],
    detectedAnomaly: null,
    timestamp: Date.now(),
  });

  it('prunes backtrack actions and cyclical mistakes from exploration trace', () => {
    const rawTrace: ExplorationActionRecord[] = [
      {
        stepIndex: 1,
        actionType: 'CLICK',
        screenBefore: dummyScreen('sig_home'),
        screenAfter: dummyScreen('sig_wrong_tab'),
        wasSuccessful: true,
      },
      {
        stepIndex: 2,
        actionType: 'GLOBAL_BACK',
        screenBefore: dummyScreen('sig_wrong_tab'),
        screenAfter: dummyScreen('sig_home'), // Navigated back to home!
        wasSuccessful: true,
      },
      {
        stepIndex: 3,
        actionType: 'CLICK',
        screenBefore: dummyScreen('sig_home'),
        screenAfter: dummyScreen('sig_search'),
        wasSuccessful: true,
      },
    ];

    const pruned = WorkflowCompiler.pruneTrace(rawTrace);
    expect(pruned.length).toBe(1);
    expect(pruned[0].screenAfter.screenSignature).toBe('sig_search');
  });

  it('parameterizes user queries into reusable $query variables', () => {
    const trace: ExplorationActionRecord[] = [
      {
        stepIndex: 1,
        actionType: 'TYPE_TEXT',
        literalInput: 'black running shoes',
        targetNode: {
          id: 'search_box',
          resourceId: 'com.amazon:id/search',
          className: 'android.widget.EditText',
          role: 'EditText',
          text: 'Search',
          contentDescription: null,
          bounds: { left: 0, top: 0, right: 100, bottom: 50 },
          isClickable: true,
          isEditable: true,
          isScrollable: false,
          isVisibleToUser: true,
          isEnabled: true,
          childrenCount: 0,
          accessibilityPath: '0.1',
        },
        screenBefore: dummyScreen('sig_home'),
        screenAfter: dummyScreen('sig_results'),
        wasSuccessful: true,
      },
    ];

    const compiled = WorkflowCompiler.compile(trace, {
      packageName: 'com.amazon.mShop.android.shopping',
      intent: 'amazon.add_product_to_cart',
      title: 'Amazon Add to Cart',
      description: 'Add to cart workflow',
      parametersMap: { 'black running shoes': 'query' },
    });

    expect(compiled.parameters).toContain('query');
    expect(compiled.steps[0].action.payload).toBe('$query');
    expect(compiled.steps[0].action.selector?.resourceId).toBe('com.amazon:id/search');
  });
});
