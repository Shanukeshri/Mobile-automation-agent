import { Workflow } from '../types/assistant';

export const DEFAULT_WORKFLOWS: Workflow[] = [
  {
    id: 'wf_amazon_add_to_cart_v1',
    packageName: 'com.amazon.mShop.android.shopping',
    intent: 'amazon.add_product_to_cart',
    title: 'Amazon: Add Product to Cart',
    description: 'Searches for a product on Amazon and adds the top matching result to cart.',
    parameters: ['query'],
    version: 1,
    confidence: 0.99,
    successCount: 42,
    failureCount: 0,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    steps: [
      {
        id: 'amz_step_1',
        name: 'Launch Amazon app',
        preconditions: {
          packageName: 'com.amazon.mShop.android.shopping',
        },
        action: {
          type: 'LAUNCH_APP',
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'ABORT',
        },
      },
      {
        id: 'amz_step_2',
        name: 'Click Amazon search box',
        preconditions: {
          packageName: 'com.amazon.mShop.android.shopping',
        },
        action: {
          type: 'CLICK',
          selector: {
            resourceIdRegex: '.*(rs_search_src_text|search_bar|search_edit_text).*',
            textRegex: '.*Search.*',
            contentDescRegex: '.*Search.*',
            role: 'EditText',
            fallbacks: [
              { textRegex: '.*Search Amazon.*' },
              { contentDescRegex: '.*Search Amazon.*' },
            ],
          },
        },
        expectedResult: {},
        recovery: {
          maxRetries: 3,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'amz_step_3',
        name: 'Enter product search query',
        preconditions: {},
        action: {
          type: 'TYPE_TEXT',
          selector: {
            role: 'EditText',
            resourceIdRegex: '.*(rs_search_src_text|search_edit_text).*',
          },
          payload: '$query',
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'amz_step_4',
        name: 'Select matching search result',
        preconditions: {},
        action: {
          type: 'CLICK',
          selector: {
            resourceIdRegex: '.*(item_title|product_title|item_container|result_row).*',
            fallbacks: [
              { textRegex: '.*$query.*' },
              { role: 'TextView' },
            ],
          },
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'amz_step_5',
        name: 'Click Add to Cart',
        preconditions: {},
        action: {
          type: 'CLICK',
          selector: {
            resourceIdRegex: '.*(add_to_cart_button|btn_add_to_cart|a-button-input).*',
            textRegex: '^Add to Cart$',
            contentDescRegex: '.*Add to Cart.*',
            role: 'Button',
            fallbacks: [
              { textRegex: '.*Add to Cart.*' },
              { textRegex: '.*Add to Basket.*' },
            ],
          },
        },
        expectedResult: {
          targetElement: {
            textRegex: '.*(Added to Cart|In your Cart).*',
          },
        },
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'amz_step_6',
        name: 'Verify cart confirmation',
        preconditions: {},
        action: {
          type: 'VERIFY_STATE',
          selector: {
            textRegex: '.*(Added to Cart|In your Cart).*',
          },
        },
        expectedResult: {},
        recovery: {
          maxRetries: 1,
          onFailure: 'ASK_USER',
        },
      },
    ],
  },
  {
    id: 'wf_testlab_add_to_cart_v1',
    packageName: 'com.tva.testlab',
    intent: 'testlab.add_to_cart',
    title: 'AgentTestLab: Add Item to Cart',
    description: 'Tests search, overlay dismissal, product selection and cart addition in TestLab.',
    parameters: ['query'],
    version: 1,
    confidence: 1.0,
    successCount: 15,
    failureCount: 0,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    steps: [
      {
        id: 'tl_step_1',
        name: 'Launch AgentTestLab',
        preconditions: {
          packageName: 'com.tva.testlab',
        },
        action: {
          type: 'LAUNCH_APP',
        },
        expectedResult: {},
        recovery: {
          maxRetries: 1,
          onFailure: 'ABORT',
        },
      },
      {
        id: 'tl_step_2',
        name: 'Type item query into search field',
        preconditions: {
          packageName: 'com.tva.testlab',
        },
        action: {
          type: 'TYPE_TEXT',
          selector: {
            resourceId: 'com.tva.testlab:id/search_input',
            role: 'EditText',
          },
          payload: '$query',
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'tl_step_3',
        name: 'Click Search button',
        preconditions: {},
        action: {
          type: 'CLICK',
          selector: {
            resourceId: 'com.tva.testlab:id/btn_search',
            textRegex: 'Search',
            role: 'Button',
          },
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'tl_step_4',
        name: 'Click product item',
        preconditions: {},
        action: {
          type: 'CLICK',
          selector: {
            resourceId: 'com.tva.testlab:id/product_row',
            fallbacks: [
              { textRegex: '.*$query.*' },
              { resourceId: 'com.tva.testlab:id/product_title' },
            ],
          },
        },
        expectedResult: {},
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
      {
        id: 'tl_step_5',
        name: 'Click Add to Cart button',
        preconditions: {},
        action: {
          type: 'CLICK',
          selector: {
            resourceId: 'com.tva.testlab:id/btn_add_to_cart',
            textRegex: 'Add to Cart',
            role: 'Button',
          },
        },
        expectedResult: {
          targetElement: {
            resourceId: 'com.tva.testlab:id/cart_badge',
          },
        },
        recovery: {
          maxRetries: 2,
          onFailure: 'RETRY_NORMALIZE',
        },
      },
    ],
  },
];
