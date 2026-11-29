import React, { useState } from 'react';
import { 
  FlatList, 
  SafeAreaView, 
  StyleSheet, 
  Text, 
  TouchableOpacity, 
  View 
} from 'react-native';
import { Workflow } from '../types/assistant';

interface WorkflowManagerProps {
  workflows: Workflow[];
  onRunWorkflow: (workflow: Workflow) => void;
}

export const WorkflowManager: React.FC<WorkflowManagerProps> = ({
  workflows,
  onRunWorkflow,
}) => {
  const [selectedWfId, setSelectedWfId] = useState<string | null>(null);

  const renderWorkflowItem = ({ item }: { item: Workflow }) => {
    const isSelected = selectedWfId === item.id;
    const confidencePercent = Math.round(item.confidence * 100);

    return (
      <View style={styles.card}>
        <TouchableOpacity 
          style={styles.cardHeader}
          onPress={() => setSelectedWfId(isSelected ? null : item.id)}
        >
          <View style={styles.titleRow}>
            <Text style={styles.workflowTitle}>{item.title}</Text>
            <View style={styles.confidenceBadge}>
              <Text style={styles.confidenceText}>{confidencePercent}%</Text>
            </View>
          </View>
          <Text style={styles.packageNameText}>{item.packageName}</Text>
          <Text style={styles.workflowDescription}>{item.description}</Text>

          <View style={styles.paramTagRow}>
            {item.parameters.map((p, idx) => (
              <View key={idx} style={styles.paramBadge}>
                <Text style={styles.paramText}>${p}</Text>
              </View>
            ))}
            <Text style={styles.stepCountText}>{item.steps.length} steps • {item.successCount} runs</Text>
          </View>
        </TouchableOpacity>

        {isSelected && (
          <View style={styles.expandedSection}>
            <Text style={styles.stepsHeading}>Compiled Execution Steps:</Text>
            {item.steps.map((step, idx) => (
              <View key={step.id} style={styles.stepRow}>
                <Text style={styles.stepIndex}>{idx + 1}.</Text>
                <View style={styles.stepInfo}>
                  <Text style={styles.stepName}>{step.name}</Text>
                  <Text style={styles.stepActionType}>
                    Action: {step.action.type} {step.action.payload ? `("${step.action.payload}")` : ''}
                  </Text>
                </View>
              </View>
            ))}

            <TouchableOpacity 
              style={styles.runButton}
              onPress={() => onRunWorkflow(item)}
            >
              <Text style={styles.runButtonText}>Run Reusable Workflow</Text>
            </TouchableOpacity>
          </View>
        )}
      </View>
    );
  };

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Persistent Application Workflows</Text>
        <Text style={styles.headerSubtitle}>
          Learned navigation paths cached locally to prevent redundant exploration.
        </Text>
      </View>

      <FlatList
        data={workflows}
        keyExtractor={item => item.id}
        renderItem={renderWorkflowItem}
        contentContainerStyle={styles.listContainer}
      />
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#0f172a',
  },
  header: {
    padding: 16,
    borderBottomWidth: 1,
    borderBottomColor: '#1e293b',
  },
  headerTitle: {
    fontSize: 18,
    fontWeight: 'bold',
    color: '#f8fafc',
  },
  headerSubtitle: {
    fontSize: 12,
    color: '#94a3b8',
    marginTop: 4,
  },
  listContainer: {
    padding: 16,
  },
  card: {
    backgroundColor: '#1e293b',
    borderRadius: 14,
    padding: 14,
    marginBottom: 12,
    borderWidth: 1,
    borderColor: '#334155',
  },
  cardHeader: {},
  titleRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  workflowTitle: {
    fontSize: 15,
    fontWeight: 'bold',
    color: '#e2e8f0',
    flex: 1,
  },
  confidenceBadge: {
    backgroundColor: '#166534',
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 10,
  },
  confidenceText: {
    color: '#86efac',
    fontSize: 11,
    fontWeight: 'bold',
  },
  packageNameText: {
    color: '#60a5fa',
    fontSize: 11,
    fontFamily: 'monospace',
    marginTop: 2,
  },
  workflowDescription: {
    color: '#cbd5e1',
    fontSize: 13,
    marginTop: 6,
    lineHeight: 18,
  },
  paramTagRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 10,
    flexWrap: 'wrap',
  },
  paramBadge: {
    backgroundColor: '#3b82f6',
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 6,
    marginRight: 6,
  },
  paramText: {
    color: '#ffffff',
    fontSize: 11,
    fontWeight: 'bold',
  },
  stepCountText: {
    color: '#94a3b8',
    fontSize: 11,
    marginLeft: 'auto',
  },
  expandedSection: {
    marginTop: 12,
    paddingTop: 12,
    borderTopWidth: 1,
    borderTopColor: '#334155',
  },
  stepsHeading: {
    color: '#94a3b8',
    fontSize: 12,
    fontWeight: 'bold',
    marginBottom: 8,
    textTransform: 'uppercase',
  },
  stepRow: {
    flexDirection: 'row',
    marginBottom: 8,
  },
  stepIndex: {
    color: '#60a5fa',
    fontSize: 12,
    fontWeight: 'bold',
    width: 20,
  },
  stepInfo: {
    flex: 1,
  },
  stepName: {
    color: '#f1f5f9',
    fontSize: 12,
    fontWeight: '600',
  },
  stepActionType: {
    color: '#64748b',
    fontSize: 11,
  },
  runButton: {
    backgroundColor: '#2563eb',
    borderRadius: 8,
    paddingVertical: 8,
    alignItems: 'center',
    marginTop: 10,
  },
  runButtonText: {
    color: '#ffffff',
    fontSize: 12,
    fontWeight: 'bold',
  },
});
