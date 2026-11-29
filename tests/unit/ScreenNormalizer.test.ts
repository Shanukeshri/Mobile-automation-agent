import { ScreenNormalizer } from '../../src/services/ScreenNormalizer';
import { SemanticScreenState } from '../../src/types/assistant';

describe('ScreenNormalizer', () => {
  it('detects and provides auto-dismiss for promotional modal overlays', () => {
    const promoState: SemanticScreenState = {
      packageName: 'com.tva.testlab',
      activityName: 'MainActivity',
      screenSignature: 'sig_promo',
      timestamp: Date.now(),
      detectedAnomaly: null,
      interactiveNodes: [
        {
          id: 'title',
          resourceId: null,
          className: 'android.widget.TextView',
          role: 'TextView',
          text: '50% Off Discount Today!',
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
          id: 'dismiss_btn',
          resourceId: 'com.tva.testlab:id/btn_dismiss',
          className: 'android.widget.Button',
          role: 'Button',
          text: 'Dismiss',
          contentDescription: null,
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

    const result = ScreenNormalizer.analyze(promoState);
    expect(result.hasAnomaly).toBe(true);
    expect(result.canAutoDismiss).toBe(true);
    expect(result.requiresUserIntervention).toBe(false);
    expect(result.dismissActionSelector?.textRegex).toBe('^Dismiss$');
  });

  it('detects blocking login screens and halts for user intervention', () => {
    const loginState: SemanticScreenState = {
      packageName: 'com.amazon.mShop.android.shopping',
      activityName: 'SignInActivity',
      screenSignature: 'sig_login',
      timestamp: Date.now(),
      detectedAnomaly: null,
      interactiveNodes: [
        {
          id: 'password_box',
          resourceId: 'com.amazon:id/ap_password',
          className: 'android.widget.EditText',
          role: 'EditText',
          text: 'Sign In to continue',
          contentDescription: null,
          bounds: { left: 50, top: 300, right: 1030, bottom: 420 },
          isClickable: true,
          isEditable: true,
          isScrollable: false,
          isVisibleToUser: true,
          isEnabled: true,
          childrenCount: 0,
          accessibilityPath: '0.1',
        },
      ],
    };

    const result = ScreenNormalizer.analyze(loginState);
    expect(result.hasAnomaly).toBe(true);
    expect(result.requiresUserIntervention).toBe(true);
    expect(result.canAutoDismiss).toBe(false);
    expect(result.anomaly?.type).toBe('LOGIN_PROMPT');
  });

  it('detects Android system permission prompts and selects Allow button', () => {
    const permState: SemanticScreenState = {
      packageName: 'com.google.android.permissioncontroller',
      activityName: 'PermissionActivity',
      screenSignature: 'sig_perm',
      timestamp: Date.now(),
      detectedAnomaly: null,
      interactiveNodes: [
        {
          id: 'allow_btn',
          resourceId: 'com.android.permissioncontroller:id/permission_allow_button',
          className: 'android.widget.Button',
          role: 'Button',
          text: 'While using the app',
          contentDescription: null,
          bounds: { left: 100, top: 1200, right: 980, bottom: 1300 },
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

    const result = ScreenNormalizer.analyze(permState);
    expect(result.hasAnomaly).toBe(true);
    expect(result.anomaly?.type).toBe('PERMISSION_DIALOG');
    expect(result.canAutoDismiss).toBe(true);
  });
});
