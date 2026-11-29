import React, { useState } from 'react';
import { 
  ActivityIndicator, 
  FlatList, 
  SafeAreaView, 
  ScrollView, 
  StyleSheet, 
  Text, 
  TextInput, 
  TouchableOpacity, 
  View 
} from 'react-native';
import { ExecutionLogEntry, ExecutionTrace } from '../types/assistant';

export interface ChatMessage {
  id: string;
  sender: 'user' | 'assistant';
  text: string;
  timestamp: number;
  trace?: ExecutionTrace;
}

interface ChatInterfaceProps {
  onSendMessage: (text: string) => Promise<void>;
  isExecuting: boolean;
  currentTrace?: ExecutionTrace;
  currentStepDescription?: string;
  onPause?: () => void;
  onResume?: () => void;
  onStop?: () => void;
}

export const ChatInterface: React.FC<ChatInterfaceProps> = ({
  onSendMessage,
  isExecuting,
  currentTrace,
  currentStepDescription,
  onPause,
  onResume,
  onStop,
}) => {
  const [inputText, setInputText] = useState('');
  const [isVoiceActive, setIsVoiceActive] = useState(false);
  const [expandedTraceId, setExpandedTraceId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: 'welcome',
      sender: 'assistant',
      text: 'Hello! I am your offline smartphone assistant. You can ask me to perform tasks across your installed applications completely without internet.',
      timestamp: Date.now(),
    },
  ]);

  const quickPrompts = [
    'Add black running shoes to my Amazon cart',
    'Open AgentTestLab and add item to cart',
    'Search for running shoes on Amazon',
    'Open YouTube and search for relaxing music',
  ];

  const handleSend = async (textToSend?: string) => {
    const text = textToSend || inputText;
    if (!text.trim() || isExecuting) return;

    const userMsg: ChatMessage = {
      id: `msg_u_${Date.now()}`,
      sender: 'user',
      text: text.trim(),
      timestamp: Date.now(),
    };

    setMessages(prev => [...prev, userMsg]);
    setInputText('');

    await onSendMessage(text.trim());
  };

  const renderLogEntry = (log: ExecutionLogEntry) => {
    const color = 
      log.level === 'SUCCESS' ? '#22c55e' :
      log.level === 'WARN' ? '#f59e0b' :
      log.level === 'ERROR' ? '#ef4444' : '#94a3b8';

    return (
      <View key={log.id} style={styles.logRow}>
        <Text style={[styles.logLevel, { color }]}>[{log.level}]</Text>
        <Text style={styles.logTime}>
          {new Date(log.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
        </Text>
        <Text style={styles.logMessage}>{log.message}</Text>
      </View>
    );
  };

  const renderMessage = ({ item }: { item: ChatMessage }) => {
    const isUser = item.sender === 'user';
    const isTraceExpanded = expandedTraceId === item.id;

    return (
      <View style={[styles.messageBubble, isUser ? styles.userBubble : styles.assistantBubble]}>
        <Text style={[styles.messageText, isUser ? styles.userText : styles.assistantText]}>
          {item.text}
        </Text>

        {item.trace && (
          <View style={styles.traceContainer}>
            <TouchableOpacity 
              style={styles.traceHeader}
              onPress={() => setExpandedTraceId(isTraceExpanded ? null : item.id)}
            >
              <Text style={styles.traceTitle}>
                {isTraceExpanded ? '▼ Hide Execution Trace' : '▶ View Execution Trace'} ({item.trace.logs.length} events)
              </Text>
              <Text style={[
                styles.traceStatusBadge,
                item.trace.status === 'COMPLETED' ? styles.statusSuccess : styles.statusRunning
              ]}>
                {item.trace.status}
              </Text>
            </TouchableOpacity>

            {isTraceExpanded && (
              <View style={styles.traceLogs}>
                {item.trace.logs.map(renderLogEntry)}
              </View>
            )}
          </View>
        )}
      </View>
    );
  };

  return (
    <SafeAreaView style={styles.container}>
      {/* Quick Prompts Bar */}
      <View style={styles.quickPromptSection}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.quickPromptScroll}>
          {quickPrompts.map((prompt, idx) => (
            <TouchableOpacity 
              key={idx} 
              style={styles.quickChip}
              onPress={() => handleSend(prompt)}
              disabled={isExecuting}
            >
              <Text style={styles.quickChipText}>{prompt}</Text>
            </TouchableOpacity>
          ))}
        </ScrollView>
      </View>

      {/* Message List */}
      <FlatList
        data={messages}
        keyExtractor={item => item.id}
        renderItem={renderMessage}
        contentContainerStyle={styles.messageList}
      />

      {/* Live Execution Progress Card */}
      {isExecuting && (
        <View style={styles.executionCard}>
          <View style={styles.executionHeader}>
            <ActivityIndicator size="small" color="#3b82f6" />
            <Text style={styles.executionCurrentStep} numberOfLines={1}>
              {currentStepDescription || 'Executing workflow...'}
            </Text>
          </View>
          {currentTrace && (
            <View style={styles.progressBarBackground}>
              <View 
                style={[
                  styles.progressBarFill, 
                  { 
                    width: `${Math.round(((currentTrace.currentStepIndex) / (currentTrace.totalSteps || 1)) * 100)}%` 
                  }
                ]} 
              />
            </View>
          )}
          <View style={styles.executionControls}>
            <TouchableOpacity style={styles.controlBtn} onPress={onPause}>
              <Text style={styles.controlBtnText}>Pause</Text>
            </TouchableOpacity>
            <TouchableOpacity style={styles.controlBtn} onPress={onResume}>
              <Text style={styles.controlBtnText}>Resume</Text>
            </TouchableOpacity>
            <TouchableOpacity style={[styles.controlBtn, styles.stopBtn]} onPress={onStop}>
              <Text style={[styles.controlBtnText, styles.stopBtnText]}>Stop</Text>
            </TouchableOpacity>
          </View>
        </View>
      )}

      {/* Input Bar */}
      <View style={styles.inputBar}>
        <TextInput
          style={styles.textInput}
          placeholder="Ask me to do anything on your phone..."
          placeholderTextColor="#64748b"
          value={inputText}
          onChangeText={setInputText}
          onSubmitEditing={() => handleSend()}
          editable={!isExecuting}
        />
        <TouchableOpacity 
          style={[styles.voiceButton, isVoiceActive && styles.voiceButtonActive]}
          onPress={() => setIsVoiceActive(!isVoiceActive)}
        >
          <Text style={styles.voiceButtonText}>{isVoiceActive ? '🔴' : '🎙️'}</Text>
        </TouchableOpacity>
        <TouchableOpacity 
          style={[styles.sendButton, (!inputText.trim() || isExecuting) && styles.sendButtonDisabled]}
          onPress={() => handleSend()}
          disabled={!inputText.trim() || isExecuting}
        >
          <Text style={styles.sendButtonText}>Send</Text>
        </TouchableOpacity>
      </View>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#0f172a',
  },
  quickPromptSection: {
    paddingVertical: 8,
    borderBottomWidth: 1,
    borderBottomColor: '#1e293b',
  },
  quickPromptScroll: {
    paddingHorizontal: 12,
  },
  quickChip: {
    backgroundColor: '#1e293b',
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 16,
    marginRight: 8,
    borderWidth: 1,
    borderColor: '#334155',
  },
  quickChipText: {
    color: '#94a3b8',
    fontSize: 12,
  },
  messageList: {
    padding: 16,
    paddingBottom: 24,
  },
  messageBubble: {
    maxWidth: '85%',
    borderRadius: 16,
    padding: 12,
    marginBottom: 12,
  },
  userBubble: {
    alignSelf: 'flex-end',
    backgroundColor: '#2563eb',
    borderBottomRightRadius: 4,
  },
  assistantBubble: {
    alignSelf: 'flex-start',
    backgroundColor: '#1e293b',
    borderBottomLeftRadius: 4,
    borderWidth: 1,
    borderColor: '#334155',
  },
  messageText: {
    fontSize: 15,
    lineHeight: 20,
  },
  userText: {
    color: '#ffffff',
  },
  assistantText: {
    color: '#f1f5f9',
  },
  traceContainer: {
    marginTop: 10,
    paddingTop: 8,
    borderTopWidth: 1,
    borderTopColor: '#334155',
  },
  traceHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  traceTitle: {
    color: '#60a5fa',
    fontSize: 12,
    fontWeight: '600',
  },
  traceStatusBadge: {
    fontSize: 10,
    fontWeight: 'bold',
    paddingHorizontal: 6,
    paddingVertical: 2,
    borderRadius: 4,
  },
  statusSuccess: {
    backgroundColor: '#166534',
    color: '#86efac',
  },
  statusRunning: {
    backgroundColor: '#1e3a8a',
    color: '#93c5fd',
  },
  traceLogs: {
    marginTop: 8,
    backgroundColor: '#020617',
    padding: 8,
    borderRadius: 8,
  },
  logRow: {
    flexDirection: 'row',
    marginBottom: 4,
  },
  logLevel: {
    fontSize: 11,
    fontFamily: 'monospace',
    fontWeight: 'bold',
    marginRight: 6,
  },
  logTime: {
    fontSize: 10,
    color: '#64748b',
    marginRight: 6,
  },
  logMessage: {
    fontSize: 11,
    color: '#cbd5e1',
    flex: 1,
  },
  executionCard: {
    backgroundColor: '#1e293b',
    marginHorizontal: 12,
    marginBottom: 8,
    padding: 12,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#3b82f6',
  },
  executionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 8,
  },
  executionCurrentStep: {
    color: '#e2e8f0',
    fontSize: 13,
    fontWeight: '600',
    marginLeft: 8,
    flex: 1,
  },
  progressBarBackground: {
    height: 4,
    backgroundColor: '#334155',
    borderRadius: 2,
    overflow: 'hidden',
    marginBottom: 8,
  },
  progressBarFill: {
    height: '100%',
    backgroundColor: '#3b82f6',
  },
  executionControls: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
  },
  controlBtn: {
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 6,
    backgroundColor: '#334155',
    marginLeft: 8,
  },
  controlBtnText: {
    color: '#e2e8f0',
    fontSize: 11,
  },
  stopBtn: {
    backgroundColor: '#7f1d1d',
  },
  stopBtnText: {
    color: '#fca5a5',
  },
  inputBar: {
    flexDirection: 'row',
    padding: 12,
    backgroundColor: '#0b1329',
    borderTopWidth: 1,
    borderTopColor: '#1e293b',
    alignItems: 'center',
  },
  textInput: {
    flex: 1,
    backgroundColor: '#1e293b',
    color: '#f8fafc',
    borderRadius: 20,
    paddingHorizontal: 16,
    paddingVertical: 8,
    fontSize: 14,
    marginRight: 8,
  },
  voiceButton: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: '#1e293b',
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 8,
  },
  voiceButtonActive: {
    backgroundColor: '#ef4444',
  },
  voiceButtonText: {
    fontSize: 16,
  },
  sendButton: {
    backgroundColor: '#2563eb',
    paddingHorizontal: 16,
    paddingVertical: 8,
    borderRadius: 18,
  },
  sendButtonDisabled: {
    backgroundColor: '#334155',
  },
  sendButtonText: {
    color: '#ffffff',
    fontWeight: '600',
    fontSize: 13,
  },
});
