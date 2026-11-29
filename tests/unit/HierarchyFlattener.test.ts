import { HierarchyFlattener, RawA11yNode } from '../../src/services/HierarchyFlattener';

describe('HierarchyFlattener', () => {
  it('maps class names and editable states correctly to semantic roles', () => {
    expect(HierarchyFlattener.mapRole('android.widget.EditText', true)).toBe('EditText');
    expect(HierarchyFlattener.mapRole('android.widget.Button', false)).toBe('Button');
    expect(HierarchyFlattener.mapRole('android.widget.TextView', false)).toBe('TextView');
    expect(HierarchyFlattener.mapRole('android.widget.CheckBox', false)).toBe('CheckBox');
    expect(HierarchyFlattener.mapRole('android.widget.Switch', false)).toBe('Switch');
    expect(HierarchyFlattener.mapRole('androidx.recyclerview.widget.RecyclerView', false)).toBe('ViewGroup');
    expect(HierarchyFlattener.mapRole('android.view.View', false)).toBe('Other');
  });

  it('prunes invisible or zero-area layout nodes', () => {
    const rawRoot: RawA11yNode = {
      className: 'android.widget.FrameLayout',
      bounds: { left: 0, top: 0, right: 1080, bottom: 2400 },
      isVisibleToUser: true,
      children: [
        {
          className: 'android.widget.LinearLayout',
          bounds: { left: 0, top: 0, right: 0, bottom: 0 }, // Zero area!
          isVisibleToUser: true,
          children: [],
        },
        {
          className: 'android.widget.Button',
          resourceId: 'com.amazon.mShop:id/add_to_cart',
          text: 'Add to Cart',
          bounds: { left: 50, top: 800, right: 1030, bottom: 920 },
          isVisibleToUser: true,
          isClickable: true,
          isEnabled: true,
        },
      ],
    };

    const flattened = HierarchyFlattener.flattenTree(rawRoot, '0', true);
    expect(flattened.length).toBe(1);
    expect(flattened[0].id).toBe('com.amazon.mShop:id/add_to_cart');
    expect(flattened[0].role).toBe('Button');
    expect(flattened[0].text).toBe('Add to Cart');
  });

  it('generates deterministic screen signatures for identical UI hierarchies', () => {
    const nodesA = [
      {
        id: 'search_bar',
        resourceId: 'com.test:id/search',
        className: 'android.widget.EditText',
        role: 'EditText' as const,
        text: 'Search',
        contentDescription: null,
        bounds: { left: 0, top: 0, right: 100, bottom: 50 },
        isClickable: true,
        isEditable: true,
        isScrollable: false,
        isVisibleToUser: true,
        isEnabled: true,
        childrenCount: 0,
        accessibilityPath: '0.1',
      },
    ];

    const sig1 = HierarchyFlattener.generateScreenSignature(nodesA, 'com.test');
    const sig2 = HierarchyFlattener.generateScreenSignature(nodesA, 'com.test');
    expect(sig1).toBe(sig2);
    expect(sig1.startsWith('sig_')).toBe(true);
  });
});
