#!/usr/bin/env ts-node
/**
 * TVA Autonomous Smartphone Assistant
 * Mock Run: Semantic Generalization & Dynamic Parameterization Engine
 *
 * Demonstrates natural language generalization where diverse sentence constructions
 * meaning the same thing with different parameters correctly map to the same
 * canonical intent with exact dynamic parameters.
 */

import { LocalIntentEngine } from '../src/services/LocalIntentEngine';

interface TestCase {
  category: string;
  input: string;
  expectedIntent: string;
  expectedParamCheck: (params: Record<string, any>) => boolean;
  expectedDescription: string;
}

const testCases: TestCase[] = [
  // --- Category 1: WhatsApp Messaging (Canonical: whatsapp.send_message) ---
  {
    category: 'WhatsApp Messaging',
    input: 'send hello bro to 9510014815 on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'hello bro',
    expectedDescription: 'recipient="9510014815", message="hello bro"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'message 9510014815 hi on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'hi',
    expectedDescription: 'recipient="9510014815", message="hi"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'send a message to mom saying dinner is ready on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === 'mom' && p.message.toLowerCase() === 'dinner is ready',
    expectedDescription: 'recipient="mom", message="dinner is ready"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'tell Alex on whatsapp that I will be late by 15 mins',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === 'Alex' && p.message.toLowerCase() === 'i will be late by 15 mins',
    expectedDescription: 'recipient="Alex", message="I will be late by 15 mins"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'on whatsapp send how are you doing to +919510014815',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '+919510014815' && p.message.toLowerCase() === 'how are you doing',
    expectedDescription: 'recipient="+919510014815", message="how are you doing"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'text 9876543210 please call me urgently on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9876543210' && p.message.toLowerCase() === 'please call me urgently',
    expectedDescription: 'recipient="9876543210", message="please call me urgently"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'whatsapp 9510014815 hello bro',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'hello bro',
    expectedDescription: 'recipient="9510014815", message="hello bro"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'send whatsapp message to John: where are the project keys?',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === 'John' && p.message.toLowerCase() === 'where are the project keys?',
    expectedDescription: 'recipient="John", message="where are the project keys?"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'send msg to 9510014815 with text see you tomorrow on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'see you tomorrow',
    expectedDescription: 'recipient="9510014815", message="see you tomorrow"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'send 9510014815 good morning on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'good morning',
    expectedDescription: 'recipient="9510014815", message="good morning"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'can you please message 9510014815 saying let us catch up on whatsapp',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === '9510014815' && p.message.toLowerCase() === 'let us catch up',
    expectedDescription: 'recipient="9510014815", message="let us catch up"',
  },
  {
    category: 'WhatsApp Messaging',
    input: 'on wa text dad I am on my way home',
    expectedIntent: 'whatsapp.send_message',
    expectedParamCheck: (p) => p.recipient === 'dad' && p.message.toLowerCase() === 'i am on my way home',
    expectedDescription: 'recipient="dad", message="I am on my way home"',
  },

  // --- Category 2: Amazon Shopping (Canonical: amazon.add_product_to_cart) ---
  {
    category: 'Amazon Shopping',
    input: 'add black running shoes to my amazon cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'black running shoes',
    expectedDescription: 'query="black running shoes"',
  },
  {
    category: 'Amazon Shopping',
    input: 'add trousers to cart on amazon',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'trousers',
    expectedDescription: 'query="trousers"',
  },
  {
    category: 'Amazon Shopping',
    input: 'add a phone charger to cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'phone charger',
    expectedDescription: 'query="phone charger"',
  },
  {
    category: 'Amazon Shopping',
    input: 'put organic green tea into my amazon cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'organic green tea',
    expectedDescription: 'query="organic green tea"',
  },
  {
    category: 'Amazon Shopping',
    input: 'open amazon and add wireless noise cancelling headphones to cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'wireless noise cancelling headphones',
    expectedDescription: 'query="wireless noise cancelling headphones"',
  },
  {
    category: 'Amazon Shopping',
    input: 'buy running shoes on amazon',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'running shoes',
    expectedDescription: 'query="running shoes"',
  },
  {
    category: 'Amazon Shopping',
    input: 'search for water bottle on amazon and put it in cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'water bottle',
    expectedDescription: 'query="water bottle"',
  },
  {
    category: 'Amazon Shopping',
    input: 'amazon add sony wh-1000xm5 to cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'sony wh-1000xm5',
    expectedDescription: 'query="sony wh-1000xm5"',
  },
  {
    category: 'Amazon Shopping',
    input: 'on amazon find mechanical keyboard and add to cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'mechanical keyboard',
    expectedDescription: 'query="mechanical keyboard"',
  },
  {
    category: 'Amazon Shopping',
    input: 'i want protein powder added to my amazon cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'protein powder',
    expectedDescription: 'query="protein powder"',
  },
  {
    category: 'Amazon Shopping',
    input: 'order phone case from amazon',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'phone case',
    expectedDescription: 'query="phone case"',
  },
  {
    category: 'Amazon Shopping',
    input: 'please put a pair of cotton socks in my amazon cart',
    expectedIntent: 'amazon.add_product_to_cart',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'cotton socks',
    expectedDescription: 'query="cotton socks"',
  },

  // --- Category 3: YouTube Search (Canonical: youtube.search_video) ---
  {
    category: 'YouTube Search',
    input: 'search lofi hip hop on youtube',
    expectedIntent: 'youtube.search_video',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'lofi hip hop',
    expectedDescription: 'query="lofi hip hop"',
  },
  {
    category: 'YouTube Search',
    input: 'open youtube and play coldplay yellow',
    expectedIntent: 'youtube.search_video',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'coldplay yellow',
    expectedDescription: 'query="coldplay yellow"',
  },
  {
    category: 'YouTube Search',
    input: 'find python programming tutorials on yt',
    expectedIntent: 'youtube.search_video',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'python programming tutorials',
    expectedDescription: 'query="python programming tutorials"',
  },
  {
    category: 'YouTube Search',
    input: 'on youtube search interstellar soundtrack',
    expectedIntent: 'youtube.search_video',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'interstellar soundtrack',
    expectedDescription: 'query="interstellar soundtrack"',
  },
  {
    category: 'YouTube Search',
    input: 'play hans zimmer live on youtube',
    expectedIntent: 'youtube.search_video',
    expectedParamCheck: (p) => p.query.toLowerCase() === 'hans zimmer live',
    expectedDescription: 'query="hans zimmer live"',
  },
];

function runMockGeneralization() {
  console.log('\n================================================================================');
  console.log('  TVA ASSISTANT: SEMANTIC GENERALIZATION & DYNAMIC PARAMETERIZATION AUDIT');
  console.log('  (Mock Execution Mode - Evaluating Intent Engine Without Tool Invocation)');
  console.log('================================================================================\n');

  let passed = 0;
  let failed = 0;
  let currentCategory = '';

  for (let i = 0; i < testCases.length; i++) {
    const tc = testCases[i];
    if (tc.category !== currentCategory) {
      currentCategory = tc.category;
      console.log(`\n--- [Category: ${currentCategory}] ---`);
    }

    const parsed = LocalIntentEngine.parseIntent(tc.input);
    const intentMatch = parsed.intent === tc.expectedIntent;
    const paramMatch = tc.expectedParamCheck(parsed.parameters);
    const isSuccess = intentMatch && paramMatch;

    if (isSuccess) {
      passed++;
      console.log(`\x1b[32m[PASS]\x1b[0m #${(i + 1).toString().padStart(2, '0')}: "${tc.input}"`);
      console.log(`       ➔ Canonical Intent: \x1b[36m${parsed.intent}\x1b[0m (pkg: ${parsed.packageName})`);
      console.log(`       ➔ Parameters: ${JSON.stringify(parsed.parameters)}`);
    } else {
      failed++;
      console.log(`\x1b[31m[FAIL]\x1b[0m #${(i + 1).toString().padStart(2, '0')}: "${tc.input}"`);
      console.log(`       ➔ Expected Intent: ${tc.expectedIntent} | Got: ${parsed.intent}`);
      console.log(`       ➔ Expected Params: ${tc.expectedDescription}`);
      console.log(`       ➔ Got Params: ${JSON.stringify(parsed.parameters)}`);
    }
  }

  console.log('\n================================================================================');
  console.log(`  EVALUATION SUMMARY: ${passed}/${testCases.length} Passed (${Math.round((passed / testCases.length) * 100)}% Accuracy)`);
  if (failed === 0) {
    console.log('  VERDICT: All sentence variations successfully generalized with dynamic parameters!');
  } else {
    console.log(`  VERDICT: ${failed} variations failed generalization.`);
  }
  console.log('================================================================================\n');

  return failed === 0;
}

const success = runMockGeneralization();
process.exit(success ? 0 : 1);
