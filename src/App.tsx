import React, { useState } from 'react';
import { 
  Alert, 
  SafeAreaView, 
  StatusBar, 
  StyleSheet, 
  Text, 
  TouchableOpacity, 
  View 
} from 'react-native';
import { ChatInterface } from './components/ChatInterface';
import { FloatingAssistantOverlay } from './components/FloatingAssistantOverlay';
import { WorkflowManager } from './components/WorkflowManager';
import { DEFAULT_WORKFLOWS } from './data/defaultWorkflows';
import { LocalIntentEngine } from './services/LocalIntentEngine';
import { ActionDriver, WorkflowEngine } from './services/WorkflowEngine';
import { ExecutionTrace, FloatingBorderColor, SemanticScreenState, Workflow } from './types/assistant';

export const App: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'chat' | 'workflows' | 'settings'>('chat');
  const [workflows, setWorkflows] = useState<Workflow[]>(DEFAULT_WORKFLOWS);
  const [isExecuting, setIsExecuting] = useState(false);
  const [currentTrace, setCurrentTrace] = useState<ExecutionTrace | undefined>();
  const [currentStepDesc, setCurrentStepDesc] = useState<string>('');
  const [floatingVisible, setFloatingVisible] = useState(false);
  const [floatingColor, setFloatingColor] = useState<FloatingBorderColor>('BLUE');
  const [progressPercent, setProgressPercent] = useState(0);

  // Active engine instance
  const [activeEngine, setActiveEngine] = useState<WorkflowEngine | null>(null);

  // Driver connecting WorkflowEngine to Android / Mock environment
  const createMockDriver = (): ActionDriver => {
    let mockStateCounter = 0;

    return {
      getCurrentScreenState: async (): Promise<SemanticScreenState> => {
        mockStateCounter++;
        return {
          packageName: 'com.amazon.mShop.android.shopping',
          activityName: 'MainActivity',
          screenSignature: `sig_${mockStateCounter}`,
          interactiveNodes: [
            {
              id: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
              resourceId: 'com.amazon.mShop.android.shopping:id/rs_search_src_text',
              className: 'android.widget.EditText',
              role: 'EditText',
              text: 'Search Amazon',
              contentDescription: 'Search Amazon',
              bounds: { left: 40, top: 120, right: 1040, bottom: 220 },
              isClickable: true,
              isEditable: true,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.1.2',
            },
            {
              id: 'com.amazon.mShop.android.shopping:id/item_title',
              resourceId: 'com.amazon.mShop.android.shopping:id/item_title',
              className: 'android.widget.TextView',
              role: 'TextView',
              text: 'Nike Men Air Running Shoes - Black',
              contentDescription: 'Product: Nike Men Air Running Shoes - Black',
              bounds: { left: 40, top: 300, right: 1040, bottom: 450 },
              isClickable: true,
              isEditable: false,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.2.1',
            },
            {
              id: 'com.amazon.mShop.android.shopping:id/add_to_cart_button',
              resourceId: 'com.amazon.mShop.android.shopping:id/add_to_cart_button',
              className: 'android.widget.Button',
              role: 'Button',
              text: 'Add to Cart',
              contentDescription: 'Add to Cart button',
              bounds: { left: 60, top: 800, right: 1020, bottom: 920 },
              isClickable: true,
              isEditable: false,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.3.0',
            },
            {
              id: 'com.amazon.mShop.android.shopping:id/cart_confirmation',
              resourceId: 'com.amazon.mShop.android.shopping:id/cart_confirmation',
              className: 'android.widget.TextView',
              role: 'TextView',
              text: 'Added to Cart',
              contentDescription: 'Item added to your shopping cart',
              bounds: { left: 40, top: 200, right: 1040, bottom: 280 },
              isClickable: false,
              isEditable: false,
              isScrollable: false,
              isVisibleToUser: true,
              isEnabled: true,
              childrenCount: 0,
              accessibilityPath: '0.1.0',
            },
          ],
          detectedAnomaly: null,
          timestamp: Date.now(),
        };
      },
      launchApp: async (pkg: string): Promise<boolean> => {
        return true;
      },
      performClick: async (node): Promise<boolean> => {
        return true;
      },
      typeText: async (node, text): Promise<boolean> => {
        return true;
      },
      clearText: async (node): Promise<boolean> => {
        return true;
      },
      scroll: async (direction): Promise<boolean> => {
        return true;
      },
      globalBack: async (): Promise<boolean> => {
        return true;
      },
      setFloatingBorderColor: (color: FloatingBorderColor) => {
        setFloatingColor(color);
      },
      updateOverlayStatus: (taskText: string, progress: number) => {
        setCurrentStepDesc(taskText);
        setProgressPercent(progress);
      },
    };
  };

  const handleUserMessage = async (query: string) => {
    setIsExecuting(true);
    setFloatingVisible(true);
    setFloatingColor('BLUE');

    // 1. Layer 1: Local LLM Intent Extraction (SmolLM / Qwen)
    setCurrentStepDesc('Understanding natural-language request...');
    const intent = LocalIntentEngine.parseIntent(query);

    // 2. Layer 2: Workflow Selection
    setCurrentStepDesc(`Finding workflow for ${intent.packageName}...`);
    let matchedWorkflow = workflows.find(w => w.intent === intent.intent);

    if (!matchedWorkflow) {
      matchedWorkflow = workflows.find(w => w.packageName === intent.packageName);
    }

    if (!matchedWorkflow) {
      Alert.alert(
        'Exploration Mode Needed',
        `No existing workflow found for "${intent.intent}". Starting autonomous discovery...`
      );
      setIsExecuting(false);
      setFloatingVisible(false);
      return;
    }

    // 3. Layer 3: Execute Workflow
    const driver = createMockDriver();
    const engine = new WorkflowEngine(driver, query);
    setActiveEngine(engine);

    try {
      const success = await engine.executeWorkflow(matchedWorkflow, intent.parameters);
      setCurrentTrace(engine.getTrace());

      if (success) {
        // Update workflow confidence
        setWorkflows(prev => prev.map(w => {
          if (w.id === matchedWorkflow?.id) {
            const newSuccess = w.successCount + 1;
            return {
              ...w,
              successCount: newSuccess,
              confidence: newSuccess / (newSuccess + w.failureCount),
              updatedAt: Date.now(),
            };
          }
          return w;
        }));
      }
    } finally {
      setIsExecuting(false);
      // Keep floating green for a moment, then fade
      setTimeout(() => {
        setFloatingVisible(false);
      }, 2500);
    }
  };

  const handleRunSpecificWorkflow = async (workflow: Workflow) => {
    setActiveTab('chat');
    setIsExecuting(true);
    setFloatingVisible(true);
    const driver = createMockDriver();
    const engine = new WorkflowEngine(driver, `Run ${workflow.title}`);
    setActiveEngine(engine);

    try {
      await engine.executeWorkflow(workflow, { query: 'black running shoes' });
      setCurrentTrace(engine.getTrace());
    } finally {
      setIsExecuting(false);
      setTimeout(() => setFloatingVisible(false), 2000);
    }
  };

  return (
    <SafeAreaView style={styles.appContainer}>
      <StatusBar barStyle="light-content" backgroundColor="#0f172a" />

      {/* Top Header */}
      <View style={styles.topHeader}>
        <View style={styles.logoRow}>
          <View style={styles.logoOrb} />
          <Text style={styles.logoText}>TVA Assistant</Text>
          <View style={styles.offlineBadge}>
            <Text style={styles.offlineText}>100% OFFLINE</Text>
          </View>
        </View>

        {/* Tab Navigation */}
        <View style={styles.tabNav}>
          <TouchableOpacity 
            style={[styles.tabButton, activeTab === 'chat' && styles.activeTabButton]}
            onPress={() => setActiveTab('chat')}
          >
            <Text style={[styles.tabText, activeTab === 'chat' && styles.activeTabText]}>Chat</Text>
          </TouchableOpacity>
          <TouchableOpacity 
            style={[styles.tabButton, activeTab === 'workflows' && styles.activeTabButton]}
            onPress={() => setActiveTab('workflows')}
          >
            <Text style={[styles.tabText, activeTab === 'workflows' && styles.activeTabText]}>
              Workflows ({workflows.length})
            </Text>
          </TouchableOpacity>
          <TouchableOpacity 
            style={[styles.tabButton, activeTab === 'settings' && styles.activeTabButton]}
            onPress={() => setActiveTab('settings')}
          >
            <Text style={[styles.tabText, activeTab === 'settings' && styles.activeTabText]}>Settings</Text>
          </TouchableOpacity>
        </View>
      </View>

      {/* Main Content Area */}
      <View style={styles.body}>
        {activeTab === 'chat' && (
          <ChatInterface
            onSendMessage={handleUserMessage}
            isExecuting={isExecuting}
            currentTrace={currentTrace}
            currentStepDescription={currentStepDesc}
            onPause={() => activeEngine?.pause()}
            onResume={() => activeEngine?.resume()}
            onStop={() => activeEngine?.stop()}
          />
        )}

        {activeTab === 'workflows' && (
          <WorkflowManager
            workflows={workflows}
            onRunWorkflow={handleRunSpecificWorkflow}
          />
        )}

        {activeTab === 'settings' && (
          <View style={styles.settingsContainer}>
            <Text style={styles.settingsTitle}>Device & Model Configurations</Text>

            <View style={styles.settingsCard}>
              <Text style={styles.settingLabel}>Local Inference Runtime</Text>
              <Text style={styles.settingValue}>llama.cpp (Embedded C++ / JNI)</Text>
              <Text style={styles.settingSub}>Quantized GGUF Model: SmolLM2-360M / Qwen2.5-0.5B</Text>
            </View>

            <View style={styles.settingsCard}>
              <Text style={styles.settingLabel}>Memory Optimization (2GB Target)</Text>
              <Text style={styles.settingValue}>Active (Budget: 350 MB)</Text>
              <Text style={styles.settingSub}>Memory-mapped GGUF weights, ephemeral context purging, zero-RAM idle</Text>
            </View>

            <View style={styles.settingsCard}>
              <Text style={styles.settingLabel}>Accessibility Service</Text>
              <Text style={styles.settingValue}>TVAAccessibilityService (Enabled)</Text>
              <Text style={styles.settingSub}>Screenshot-free DOM inspection via Android Accessibility APIs</Text>
            </View>

            <View style={styles.settingsCard}>
              <Text style={styles.settingLabel}>Floating Overlay Permissions</Text>
              <Text style={styles.settingValue}>Granted (TYPE_APPLICATION_OVERLAY)</Text>
              <Text style={styles.settingSub}>Enables draggable glowing orb and colored border HUD</Text>
            </View>
          </View>
        )}
      </View>

      {/* Floating Assistant Orb & Glowing Borders */}
      <FloatingAssistantOverlay
        visible={floatingVisible}
        borderColor={floatingColor}
        currentTask={currentStepDesc}
        progressPercent={progressPercent}
        onPause={() => activeEngine?.pause()}
        onResume={() => activeEngine?.resume()}
        onStop={() => activeEngine?.stop()}
        onOpenFullApp={() => {
          setActiveTab('chat');
        }}
      />
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  appContainer: {
    flex: 1,
    backgroundColor: '#0b1329',
  },
  topHeader: {
    backgroundColor: '#0f172a',
    borderBottomWidth: 1,
    borderBottomColor: '#1e293b',
    paddingTop: 8,
  },
  logoRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 16,
    marginBottom: 8,
  },
  logoOrb: {
    width: 14,
    height: 14,
    borderRadius: 7,
    backgroundColor: '#3b82f6',
    marginRight: 8,
    shadowColor: '#3b82f6',
    shadowOffset: { width: 0, height: 0 },
    shadowOpacity: 0.9,
    shadowRadius: 6,
  },
  logoText: {
    fontSize: 16,
    fontWeight: 'bold',
    color: '#f8fafc',
    flex: 1,
  },
  offlineBadge: {
    backgroundColor: '#166534',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 12,
  },
  offlineText: {
    color: '#86efac',
    fontSize: 10,
    fontWeight: 'bold',
  },
  tabNav: {
    flexDirection: 'row',
    paddingHorizontal: 12,
  },
  tabButton: {
    paddingVertical: 8,
    paddingHorizontal: 14,
    borderBottomWidth: 2,
    borderBottomColor: 'transparent',
  },
  activeTabButton: {
    borderBottomColor: '#3b82f6',
  },
  tabText: {
    color: '#94a3b8',
    fontSize: 13,
    fontWeight: '600',
  },
  activeTabText: {
    color: '#f8fafc',
  },
  body: {
    flex: 1,
  },
  settingsContainer: {
    padding: 16,
  },
  settingsTitle: {
    color: '#f8fafc',
    fontSize: 16,
    fontWeight: 'bold',
    marginBottom: 16,
  },
  settingsCard: {
    backgroundColor: '#1e293b',
    borderRadius: 12,
    padding: 14,
    marginBottom: 12,
    borderWidth: 1,
    borderColor: '#334155',
  },
  settingLabel: {
    color: '#94a3b8',
    fontSize: 11,
    textTransform: 'uppercase',
    fontWeight: 'bold',
  },
  settingValue: {
    color: '#f8fafc',
    fontSize: 14,
    fontWeight: '600',
    marginTop: 4,
  },
  settingSub: {
    color: '#64748b',
    fontSize: 12,
    marginTop: 2,
  },
});

export default App;
