import { DEFAULT_WORKFLOWS } from '../../src/data/defaultWorkflows';
import { LocalIntentEngine } from '../../src/services/LocalIntentEngine';
import { ActionDriver, WorkflowEngine } from '../../src/services/WorkflowEngine';
import { FloatingBorderColor, SemanticScreenState } from '../../src/types/assistant';

describe('Integration Test: AgentTestLab Promo Recovery and Delayed UI Flow', () => {
  it('automatically detects and dismisses promo popup before proceeding to add item to cart', async () => {
    const userQuery = 'Add running shoes to cart in AgentTestLab';
    const intent = LocalIntentEngine.parseIntent(userQuery);

    const workflow = DEFAULT_WORKFLOWS.find(w => w.intent === 'testlab.add_to_cart');
    expect(workflow).toBeDefined();
    if (!workflow) return;

    let promoDismissed = false;
    let stepIndex = 0;
    const borderColors: FloatingBorderColor[] = [];
    const eventsLogged: string[] = [];

    // Screen states simulating a sudden intrusive promo modal appearing
    const getMockScreen = (): SemanticScreenState => {
      // If promo not yet dismissed, return promo overlay state
      if (!promoDismissed && stepIndex > 0) {
        return {
          packageName: 'com.tva.testlab',
          activityName: 'MainActivity',
          screenSignature: 'sig_promo_active',
          timestamp: Date.now(),
          detectedAnomaly: null,
          interactiveNodes: [
            {
              id: 'promo_title',
              resourceId: null,
              className: 'android.widget.TextView',
              role: 'TextView',
              text: 'Special Flash Sale 50% Off!',
              contentDescription: null,
              bounds: { left: 100, top: 400, right: 980, bottom: 500 },
              isClickable: false,
              isEditable: false,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.1',
            },
            {
              id: 'com.tva.testlab:id/btn_dismiss_promo',
              resourceId: 'com.tva.testlab:id/btn_dismiss_promo',
              className: 'android.widget.Button',
              role: 'Button',
              text: 'Dismiss',
              contentDescription: 'Dismiss promo',
              bounds: { left: 200, top: 600, right: 880, bottom: 700 },
              isClickable: true,
              isEditable: false,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.2',
            },
          ],
        };
      }

      // Normal application states after promo dismissal
      return {
        packageName: 'com.tva.testlab',
        activityName: 'MainActivity',
        screenSignature: `sig_step_${stepIndex}`,
        timestamp: Date.now(),
        detectedAnomaly: null,
        interactiveNodes: [
          {
            id: 'com.tva.testlab:id/search_input',
            resourceId: 'com.tva.testlab:id/search_input',
            className: 'android.widget.EditText',
            role: 'EditText',
            text: stepIndex >= 2 ? 'running shoes' : '',
            contentDescription: 'Search input',
            bounds: { left: 40, top: 100, right: 800, bottom: 200 },
            isClickable: true,
            isEditable: true,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.1',
          },
          {
            id: 'com.tva.testlab:id/btn_search',
            resourceId: 'com.tva.testlab:id/btn_search',
            className: 'android.widget.Button',
            role: 'Button',
            text: 'Search',
            contentDescription: 'Search button',
            bounds: { left: 820, top: 100, right: 1040, bottom: 200 },
            isClickable: true,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.2',
          },
          {
            id: 'com.tva.testlab:id/product_row',
            resourceId: 'com.tva.testlab:id/product_row',
            className: 'android.widget.LinearLayout',
            role: 'ViewGroup',
            text: 'Premium running shoes',
            contentDescription: 'Product result row',
            bounds: { left: 40, top: 250, right: 1040, bottom: 450 },
            isClickable: true,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.3',
          },
          {
            id: 'com.tva.testlab:id/btn_add_to_cart',
            resourceId: 'com.tva.testlab:id/btn_add_to_cart',
            className: 'android.widget.Button',
            role: 'Button',
            text: 'Add to Cart',
            contentDescription: 'Add to Cart',
            bounds: { left: 60, top: 500, right: 1020, bottom: 620 },
            isClickable: true,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.4',
          },
          {
            id: 'com.tva.testlab:id/cart_badge',
            resourceId: 'com.tva.testlab:id/cart_badge',
            className: 'android.widget.TextView',
            role: 'TextView',
            text: 'Cart: 1',
            contentDescription: 'Cart items',
            bounds: { left: 900, top: 40, right: 1040, bottom: 90 },
            isClickable: false,
            isEditable: false,
            isScrollable: false,
            isVisibleToUser: true,
            isEnabled: true,
            childrenCount: 0,
            accessibilityPath: '0.0',
          },
        ],
      };
    };

    const driver: ActionDriver = {
      getCurrentScreenState: async () => getMockScreen(),
      launchApp: async (pkg) => {
        eventsLogged.push(`Launched: ${pkg}`);
        stepIndex++;
        return true;
      },
      performClick: async (node) => {
        eventsLogged.push(`Clicked: ${node.id}`);
        if (node.id.includes('dismiss') || node.text === 'Dismiss') {
          promoDismissed = true;
          eventsLogged.push('AUTO_DISMISSED_PROMO');
        } else {
          stepIndex++;
        }
        return true;
      },
      typeText: async (node, text) => {
        eventsLogged.push(`Typed: "${text}"`);
        stepIndex++;
        return true;
      },
      clearText: async () => true,
      scroll: async () => true,
      globalBack: async () => true,
      setFloatingBorderColor: (c) => borderColors.push(c),
      updateOverlayStatus: () => {},
    };

    const engine = new WorkflowEngine(driver, userQuery);
    const success = await engine.executeWorkflow(workflow, { query: 'running shoes' });

    expect(success).toBe(true);
    expect(eventsLogged).toContain('AUTO_DISMISSED_PROMO');
    expect(borderColors).toContain('AMBER'); // Recovery / Auto-dismiss signal
    expect(borderColors[borderColors.length - 1]).toBe('GREEN'); // Final completion
  }, 30000);
});
