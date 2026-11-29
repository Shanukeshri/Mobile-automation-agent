import { DEFAULT_WORKFLOWS } from '../../src/data/defaultWorkflows';
import { LocalIntentEngine } from '../../src/services/LocalIntentEngine';
import { ActionDriver, WorkflowEngine } from '../../src/services/WorkflowEngine';
import { FloatingBorderColor, SemanticScreenState } from '../../src/types/assistant';

describe('Integration Test: Amazon Add To Cart End-to-End Workflow', () => {
  it('executes full sequence: natural language parsing -> workflow execution -> readiness latch -> verification', async () => {
    const userQuery = 'Add black running shoes to my Amazon cart';

    // 1. Layer 1: Natural Language Intent Parsing via Local Model / Engine
    const intent = LocalIntentEngine.parseIntent(userQuery);
    expect(intent.packageName).toBe('com.amazon.mShop.android.shopping');
    expect(intent.intent).toBe('amazon.add_product_to_cart');
    expect(intent.parameters.query).toBe('black running shoes');

    // 2. Layer 2: Retrieve Reusable Workflow
    const workflow = DEFAULT_WORKFLOWS.find(w => w.intent === intent.intent);
    expect(workflow).toBeDefined();
    if (!workflow) return;

    // 3. Mock Driver Simulating Android OS and Target App Screens
    let currentScreenStateIndex = 0;
    const borderColorsObserved: FloatingBorderColor[] = [];
    const actionsDispatched: string[] = [];

    // Screen progression for Amazon automation flow
    const screenStates: SemanticScreenState[] = [
      // 0: Initial Launcher State
      {
        packageName: 'com.amazon.mShop.android.shopping',
        activityName: 'HomeScreen',
        screenSignature: 'sig_home',
        timestamp: Date.now(),
        detectedAnomaly: null,
        interactiveNodes: [
          {
            id: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
            resourceId: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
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
          },
        ],
      },
      // 1: Search Field Focused
      {
        packageName: 'com.amazon.mShop.android.shopping',
        activityName: 'SearchScreen',
        screenSignature: 'sig_search_active',
        timestamp: Date.now(),
        detectedAnomaly: null,
        interactiveNodes: [
          {
            id: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
            resourceId: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
            className: 'android.widget.EditText',
            role: 'EditText',
            text: 'black running shoes',
            contentDescription: 'Search field',
            bounds: { left: 40, top: 100, right: 1040, bottom: 200 },
            isClickable: true,
            isEditable: true,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.1',
          },
          {
            id: 'com.amazon.mShop.android.shopping:id/item_title',
            resourceId: 'com.amazon.mShop.android.shopping:id/item_title',
            className: 'android.widget.TextView',
            role: 'TextView',
            text: 'Nike Air Men Running Shoes (Black)',
            contentDescription: 'Product result',
            bounds: { left: 40, top: 300, right: 1040, bottom: 450 },
            isClickable: true,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.2',
          },
        ],
      },
      // 2: Product Detail Page
      {
        packageName: 'com.amazon.mShop.android.shopping',
        activityName: 'ProductDetailScreen',
        screenSignature: 'sig_pdp',
        timestamp: Date.now(),
        detectedAnomaly: null,
        interactiveNodes: [
          {
            id: 'com.amazon.mShop.android.shopping:id/add_to_cart_button',
            resourceId: 'com.amazon.mShop.android.shopping:id/add_to_cart_button',
            className: 'android.widget.Button',
            role: 'Button',
            text: 'Add to Cart',
            contentDescription: 'Add to Cart',
            bounds: { left: 50, top: 800, right: 1030, bottom: 920 },
            isClickable: true,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.3',
          },
        ],
      },
      // 3: Cart Updated Confirmation
      {
        packageName: 'com.amazon.mShop.android.shopping',
        activityName: 'CartConfirmationScreen',
        screenSignature: 'sig_cart_updated',
        timestamp: Date.now(),
        detectedAnomaly: null,
        interactiveNodes: [
          {
            id: 'cart_msg',
            resourceId: null,
            className: 'android.widget.TextView',
            role: 'TextView',
            text: 'Added to Cart',
            contentDescription: null,
            bounds: { left: 50, top: 200, right: 1030, bottom: 300 },
            isClickable: false,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.1',
          },
        ],
      },
    ];

    const driver: ActionDriver = {
      getCurrentScreenState: async () => {
        const state = screenStates[Math.min(currentScreenStateIndex, screenStates.length - 1)];
        return state;
      },
      launchApp: async (pkg) => {
        actionsDispatched.push(`LAUNCH_APP: ${pkg}`);
        currentScreenStateIndex = 0;
        return true;
      },
      performClick: async (node) => {
        actionsDispatched.push(`CLICK: ${node.id}`);
        if (node.id.includes('rs_search_src_text')) {
          currentScreenStateIndex = 1; // Transition to search screen
        } else if (node.id.includes('item_title')) {
          currentScreenStateIndex = 2; // Transition to PDP
        } else if (node.id.includes('add_to_cart_button')) {
          currentScreenStateIndex = 3; // Transition to Cart confirmation
        } else {
          currentScreenStateIndex++;
        }
        return true;
      },
      typeText: async (node, text) => {
        actionsDispatched.push(`TYPE: "${text}" into ${node.id}`);
        currentScreenStateIndex = 1; // Retain search results screen
        return true;
      },
      clearText: async () => true,
      scroll: async () => true,
      globalBack: async () => true,
      setFloatingBorderColor: (color) => {
        borderColorsObserved.push(color);
      },
      updateOverlayStatus: () => {},
    };

    // 4. Run Workflow Engine
    const engine = new WorkflowEngine(driver, userQuery);
    const success = await engine.executeWorkflow(workflow, intent.parameters);
    if (!success) {
      console.log('Trace logs on failure:', JSON.stringify(engine.getTrace().logs, null, 2));
    }

    expect(success).toBe(true);

    // 5. Verify Execution Trace
    const trace = engine.getTrace();
    expect(trace.status).toBe('COMPLETED');
    expect(trace.totalSteps).toBe(workflow.steps.length);
    expect(trace.currentStepIndex).toBe(workflow.steps.length);

    // 6. Verify Visual Glowing Edge Color Signals
    expect(borderColorsObserved).toContain('BLUE');          // Active execution
    expect(borderColorsObserved).toContain('PULSING_BLUE');  // Waiting on UI readiness
    expect(borderColorsObserved[borderColorsObserved.length - 1]).toBe('GREEN'); // Successful completion

    // 7. Verify Semantic Actions Dispatched
    expect(actionsDispatched).toContain('LAUNCH_APP: com.amazon.mShop.android.shopping');
    expect(actionsDispatched).toContain('CLICK: com.amazon.mShop.android.shopping:id/rs_search_src_text');
    expect(actionsDispatched).toContain('TYPE: "black running shoes" into com.amazon.mShop.android.shopping:id/rs_search_src_text');
    expect(actionsDispatched).toContain('CLICK: com.amazon.mShop.android.shopping:id/item_title');
    expect(actionsDispatched).toContain('CLICK: com.amazon.mShop.android.shopping:id/add_to_cart_button');
  }, 30000);
});
