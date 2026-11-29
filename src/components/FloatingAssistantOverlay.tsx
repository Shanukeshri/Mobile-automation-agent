import React, { useState } from 'react';
import { 
  Dimensions, 
  Modal, 
  StyleSheet, 
  Text, 
  TouchableOpacity, 
  View 
} from 'react-native';
import { FloatingBorderColor } from '../types/assistant';

interface FloatingAssistantOverlayProps {
  visible: boolean;
  borderColor: FloatingBorderColor;
  currentTask: string;
  progressPercent: number;
  onPause: () => void;
  onResume: () => void;
  onStop: () => void;
  onOpenFullApp: () => void;
}

export const FloatingAssistantOverlay: React.FC<FloatingAssistantOverlayProps> = ({
  visible,
  borderColor,
  currentTask,
  progressPercent,
  onPause,
  onResume,
  onStop,
  onOpenFullApp,
}) => {
  const [isExpanded, setIsExpanded] = useState(false);

  if (!visible) return null;

  const getBorderColorCode = (): string => {
    switch (borderColor) {
      case 'BLUE':
      case 'PULSING_BLUE':
        return '#3b82f6';
      case 'AMBER':
        return '#f59e0b';
      case 'ORANGE':
        return '#f97316';
      case 'GREEN':
        return '#22c55e';
      case 'RED':
        return '#ef4444';
      default:
        return '#3b82f6';
    }
  };

  const activeColor = getBorderColorCode();

  return (
    <View pointerEvents="box-none" style={StyleSheet.absoluteFill}>
      {/* Animated Glowing Screen Borders */}
      <View 
        pointerEvents="none" 
        style={[
          styles.screenBorderGlow, 
          { borderColor: activeColor, shadowColor: activeColor }
        ]} 
      />

      {/* Floating Assistant Orb (Collapsed) */}
      {!isExpanded ? (
        <TouchableOpacity
          activeOpacity={0.8}
          style={[styles.floatingOrb, { borderColor: activeColor, shadowColor: activeColor }]}
          onPress={() => setIsExpanded(true)}
        >
          <View style={[styles.orbInnerCore, { backgroundColor: activeColor }]} />
        </TouchableOpacity>
      ) : (
        /* Floating Control Panel (Expanded) */
        <View style={styles.expandedPanelContainer}>
          <View style={[styles.expandedPanel, { borderColor: activeColor }]}>
            <View style={styles.panelHeader}>
              <View style={[styles.statusDot, { backgroundColor: activeColor }]} />
              <Text style={styles.panelTitle} numberOfLines={1}>
                {currentTask || 'Assistant Active'}
              </Text>
              <TouchableOpacity onPress={() => setIsExpanded(false)} style={styles.closeBtn}>
                <Text style={styles.closeBtnText}>✕</Text>
              </TouchableOpacity>
            </View>

            {/* Progress Bar */}
            <View style={styles.progressContainer}>
              <View style={[styles.progressFill, { width: `${progressPercent}%`, backgroundColor: activeColor }]} />
            </View>
            <Text style={styles.progressText}>{progressPercent}% completed</Text>

            {/* Action Buttons */}
            <View style={styles.panelButtons}>
              <TouchableOpacity style={styles.hudButton} onPress={onPause}>
                <Text style={styles.hudButtonText}>Pause</Text>
              </TouchableOpacity>
              <TouchableOpacity style={styles.hudButton} onPress={onResume}>
                <Text style={styles.hudButtonText}>Resume</Text>
              </TouchableOpacity>
              <TouchableOpacity style={[styles.hudButton, styles.stopHudButton]} onPress={onStop}>
                <Text style={[styles.hudButtonText, styles.stopHudText]}>Stop</Text>
              </TouchableOpacity>
              <TouchableOpacity style={[styles.hudButton, styles.openAppButton]} onPress={onOpenFullApp}>
                <Text style={styles.hudButtonText}>Open Chat</Text>
              </TouchableOpacity>
            </View>
          </View>
        </View>
      )}
    </View>
  );
};

const { width, height } = Dimensions.get('window');

const styles = StyleSheet.create({
  screenBorderGlow: {
    ...StyleSheet.absoluteFillObject,
    borderWidth: 4,
    borderRadius: 24,
    shadowOffset: { width: 0, height: 0 },
    shadowOpacity: 0.8,
    shadowRadius: 10,
    elevation: 8,
  },
  floatingOrb: {
    position: 'absolute',
    top: 120,
    right: 16,
    width: 54,
    height: 54,
    borderRadius: 27,
    backgroundColor: 'rgba(15, 23, 42, 0.85)',
    borderWidth: 2,
    justifyContent: 'center',
    alignItems: 'center',
    shadowOffset: { width: 0, height: 0 },
    shadowOpacity: 0.9,
    shadowRadius: 12,
    elevation: 10,
  },
  orbInnerCore: {
    width: 20,
    height: 20,
    borderRadius: 10,
  },
  expandedPanelContainer: {
    position: 'absolute',
    top: 100,
    left: 20,
    right: 20,
    alignItems: 'center',
  },
  expandedPanel: {
    width: '100%',
    backgroundColor: 'rgba(15, 23, 42, 0.92)',
    borderRadius: 16,
    padding: 14,
    borderWidth: 1.5,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 6 },
    shadowOpacity: 0.4,
    shadowRadius: 16,
    elevation: 12,
  },
  panelHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 10,
  },
  statusDot: {
    width: 10,
    height: 10,
    borderRadius: 5,
    marginRight: 8,
  },
  panelTitle: {
    flex: 1,
    color: '#f8fafc',
    fontSize: 13,
    fontWeight: 'bold',
  },
  closeBtn: {
    padding: 4,
  },
  closeBtnText: {
    color: '#94a3b8',
    fontSize: 14,
  },
  progressContainer: {
    height: 6,
    backgroundColor: '#334155',
    borderRadius: 3,
    overflow: 'hidden',
    marginBottom: 4,
  },
  progressFill: {
    height: '100%',
  },
  progressText: {
    color: '#94a3b8',
    fontSize: 11,
    textAlign: 'right',
    marginBottom: 10,
  },
  panelButtons: {
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  hudButton: {
    backgroundColor: '#334155',
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 8,
  },
  hudButtonText: {
    color: '#f1f5f9',
    fontSize: 12,
    fontWeight: '500',
  },
  stopHudButton: {
    backgroundColor: '#7f1d1d',
  },
  stopHudText: {
    color: '#fca5a5',
  },
  openAppButton: {
    backgroundColor: '#2563eb',
  },
});
