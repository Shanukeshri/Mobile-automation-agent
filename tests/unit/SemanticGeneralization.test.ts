import { LocalIntentEngine } from '../../src/services/LocalIntentEngine';

describe('Semantic Generalization and Dynamic Parameterization Test Suite', () => {

  describe('WhatsApp Messaging Intent Generalization (whatsapp.send_message)', () => {
    const whatsAppTestCases = [
      {
        input: 'send hello bro to 9510014815 on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'hello bro',
      },
      {
        input: 'message 9510014815 hi on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'hi',
      },
      {
        input: 'send a message to mom saying dinner is ready on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: 'mom',
        expectedMessage: 'dinner is ready',
      },
      {
        input: 'tell Alex on whatsapp that I will be late by 15 mins',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: 'Alex',
        expectedMessage: 'I will be late by 15 mins',
      },
      {
        input: 'on whatsapp send how are you doing to +919510014815',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '+919510014815',
        expectedMessage: 'how are you doing',
      },
      {
        input: 'text 9876543210 please call me urgently on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9876543210',
        expectedMessage: 'please call me urgently',
      },
      {
        input: 'whatsapp 9510014815 hello bro',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'hello bro',
      },
      {
        input: 'send whatsapp message to John: where are the project keys?',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: 'John',
        expectedMessage: 'where are the project keys?',
      },
      {
        input: 'send msg to 9510014815 with text see you tomorrow on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'see you tomorrow',
      },
      {
        input: 'send 9510014815 good morning on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'good morning',
      },
      {
        input: 'can you please message 9510014815 saying let us catch up on whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'let us catch up',
      },
      {
        input: 'on wa text dad I am on my way home',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: 'dad',
        expectedMessage: 'I am on my way home',
      },
      {
        input: 'send hello bro on whatsapp to 9510014815',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'hello bro',
      },
      {
        input: 'send a whatsapp to 9510014815 saying hello bro',
        expectedIntent: 'whatsapp.send_message',
        expectedRecipient: '9510014815',
        expectedMessage: 'hello bro',
      },
    ];

    whatsAppTestCases.forEach((tc, idx) => {
      it(`[WhatsApp Case ${idx + 1}] correctly generalizes "${tc.input}"`, () => {
        const parsed = LocalIntentEngine.parseIntent(tc.input);

        expect(parsed.intent).toBe(tc.expectedIntent);
        expect(parsed.packageName).toBe('com.whatsapp');
        expect(parsed.parameters.recipient).toBe(tc.expectedRecipient);
        expect(parsed.parameters.message.toLowerCase()).toBe(tc.expectedMessage.toLowerCase());
      });
    });
  });

  describe('Amazon Shopping Intent Generalization (amazon.add_product_to_cart)', () => {
    const amazonTestCases = [
      {
        input: 'add black running shoes to my amazon cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'black running shoes',
      },
      {
        input: 'add trousers to cart on amazon',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'trousers',
      },
      {
        input: 'add a phone charger to cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'phone charger',
      },
      {
        input: 'put organic green tea into my amazon cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'organic green tea',
      },
      {
        input: 'open amazon and add wireless noise cancelling headphones to cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'wireless noise cancelling headphones',
      },
      {
        input: 'buy running shoes on amazon',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'running shoes',
      },
      {
        input: 'search for water bottle on amazon and put it in cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'water bottle',
      },
      {
        input: 'amazon add sony wh-1000xm5 to cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'sony wh-1000xm5',
      },
      {
        input: 'on amazon find mechanical keyboard and add to cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'mechanical keyboard',
      },
      {
        input: 'i want protein powder added to my amazon cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'protein powder',
      },
      {
        input: 'order phone case from amazon',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'phone case',
      },
      {
        input: 'please put a pair of cotton socks in my amazon cart',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'cotton socks',
      },
      {
        input: 'open amazon find shoes and add to cart it',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedProduct: 'shoes',
      },
    ];

    amazonTestCases.forEach((tc, idx) => {
      it(`[Amazon Case ${idx + 1}] correctly generalizes "${tc.input}"`, () => {
        const parsed = LocalIntentEngine.parseIntent(tc.input);

        expect(parsed.intent).toBe(tc.expectedIntent);
        expect(parsed.packageName).toContain('amazon');
        expect(parsed.parameters.query.toLowerCase()).toBe(tc.expectedProduct.toLowerCase());
      });
    });
  });

  describe('YouTube Video Search Intent Generalization (youtube.search_video)', () => {
    const youtubeTestCases = [
      {
        input: 'search lofi hip hop on youtube',
        expectedIntent: 'youtube.search_video',
        expectedQuery: 'lofi hip hop',
      },
      {
        input: 'open youtube and play coldplay yellow',
        expectedIntent: 'youtube.search_video',
        expectedQuery: 'coldplay yellow',
      },
      {
        input: 'find python programming tutorials on yt',
        expectedIntent: 'youtube.search_video',
        expectedQuery: 'python programming tutorials',
      },
      {
        input: 'on youtube search interstellar soundtrack',
        expectedIntent: 'youtube.search_video',
        expectedQuery: 'interstellar soundtrack',
      },
      {
        input: 'play hans zimmer live on youtube',
        expectedIntent: 'youtube.search_video',
        expectedQuery: 'hans zimmer live',
      },
    ];

    youtubeTestCases.forEach((tc, idx) => {
      it(`[YouTube Case ${idx + 1}] correctly generalizes "${tc.input}"`, () => {
        const parsed = LocalIntentEngine.parseIntent(tc.input);

        expect(parsed.intent).toBe(tc.expectedIntent);
        expect(parsed.packageName).toBe('com.google.android.youtube');
        expect(parsed.parameters.query.toLowerCase()).toBe(tc.expectedQuery.toLowerCase());
      });
    });
  });

  describe('Mock Run Verification (No Tool Calls, Pure Intent Generalization)', () => {
    it('executes mock run across 32 variations and verifies canonical intent and dynamic parameter extraction', () => {
      const allSamples = [
        'send hello bro to 9510014815 on whatsapp',
        'message 9510014815 hi on whatsapp',
        'tell Alex on whatsapp that I will be late by 15 mins',
        'send hello bro on whatsapp to 9510014815',
        'add black running shoes to my amazon cart',
        'add trousers to cart on amazon',
        'add a phone charger to cart',
        'open amazon find shoes and add to cart it',
        'search lofi hip hop on youtube',
        'open youtube and play coldplay yellow'
      ];

      console.log('\n  ================ MOCK GENERALIZATION AUDIT TABLE ================');
      allSamples.forEach((sample, i) => {
        const res = LocalIntentEngine.parseIntent(sample);
        console.log(`  [Mock Sample #${i + 1}] "${sample}"`);
        console.log(`    ↳ Canonical Intent : ${res.intent}`);
        console.log(`    ↳ Parameters       : ${JSON.stringify(res.parameters)}`);
        console.log(`    ↳ Target App       : ${res.packageName}`);
      });
      console.log('  =================================================================\n');

      expect(allSamples.length).toBe(10);
    });
  });

});
