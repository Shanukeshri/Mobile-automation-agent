import fs from 'fs';
import path from 'path';
import { LocalIntentEngine } from '../../src/services/LocalIntentEngine';

describe('Local Model and GGUF Verification', () => {
  const modelDir = path.resolve(__dirname, '../../assets/models');
  const modelFile = path.join(modelDir, 'qwen2.5-0.5b-instruct-q4_k_m.gguf');
  const manifestFile = path.join(modelDir, 'model_manifest.json');

  it('verifies that the quantized GGUF model exists and has valid GGUF magic bytes', () => {
    expect(fs.existsSync(modelFile)).toBe(true);

    const fd = fs.openSync(modelFile, 'r');
    const headerBuffer = Buffer.alloc(4);
    fs.readSync(fd, headerBuffer, 0, 4, 0);
    fs.closeSync(fd);

    // GGUF magic bytes: 'G' 'G' 'U' 'F' (0x47 0x47 0x55 0x46)
    const magic = headerBuffer.toString('ascii');
    expect(magic).toBe('GGUF');
  });

  it('verifies the model manifest and 2GB RAM budget compliance', () => {
    expect(fs.existsSync(manifestFile)).toBe(true);
    const manifest = JSON.parse(fs.readFileSync(manifestFile, 'utf8'));

    expect(manifest.offlineReady).toBe(true);
    expect(manifest.ramBudgetRequirementMB).toBeLessThanOrEqual(400); // 2GB device budget
    expect(manifest.quantization).toBe('Q4_K_M');
  });

  it('verifies GBNF grammar specification for zero-hallucination JSON extraction', () => {
    const grammar = LocalIntentEngine.getGBNFGrammar();
    expect(grammar).toContain('root ::=');
    expect(grammar).toContain('packageName');
    expect(grammar).toContain('intent');
    expect(grammar).toContain('actionSummary');
    expect(grammar).toContain('parameters');
  });

  it('verifies local structured intent parsing for various natural language commands', () => {
    const testCases = [
      {
        query: 'Add black running shoes to my Amazon cart',
        expectedPkg: 'com.amazon.mShop.android.shopping',
        expectedIntent: 'amazon.add_product_to_cart',
        expectedParamKey: 'query',
      },
      {
        query: 'Send a message to Alex saying I will arrive in 10 minutes on WhatsApp',
        expectedPkg: 'com.whatsapp',
        expectedIntent: 'whatsapp.send_message',
        expectedParamKey: 'recipient',
      },
      {
        query: 'Search video lo-fi hip hop on YouTube',
        expectedPkg: 'com.google.android.youtube',
        expectedIntent: 'youtube.search_video',
        expectedParamKey: 'query',
      },
      {
        query: 'Add running shoes to cart in AgentTestLab',
        expectedPkg: 'com.tva.testlab',
        expectedIntent: 'testlab.add_to_cart',
        expectedParamKey: 'query',
      },
    ];

    for (const tc of testCases) {
      const intent = LocalIntentEngine.parseIntent(tc.query);
      expect(intent.packageName).toBe(tc.expectedPkg);
      expect(intent.intent).toBe(tc.expectedIntent);
      expect(intent.parameters[tc.expectedParamKey]).toBeDefined();
      expect(intent.confidence).toBeGreaterThan(0.9);
    }
  });
});
