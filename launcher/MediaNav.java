package local.qing.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** Local focus navigation for the stock file manager. No text is collected. */
public final class MediaNav extends AccessibilityService {
    private static final String EXPLORER = "com.hisilicon.explorer";
    private static MediaNav instance;

    @Override protected void onServiceConnected() { instance = this; }
    @Override public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }
    @Override public void onInterrupt() {}
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // Query focus only on a paired key press, never from event contents.
    }

    private static boolean allowed(AccessibilityNodeInfo node) {
        return node != null && EXPLORER.equals(node.getPackageName()) && node.isEnabled();
    }

    static String navigate(int key) {
        MediaNav service = instance;
        if (service == null) return "多媒体导航未启用，请返回主页";
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return "请先返回桌面";
        AccessibilityNodeInfo current = null, next = null;
        try {
            if (!allowed(root)) return "请先返回桌面";
            if (key == 4) return service.performGlobalAction(GLOBAL_ACTION_BACK) ? "已返回" : "无法返回";
            current = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (!allowed(current)) return "当前视图不支持方向键";
            if (key == 23) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK) ? "已确认" : "当前项目无法打开";
            }
            if (key < 19 || key > 22) return "未知按键";
            int direction = new int[]{View.FOCUS_UP,View.FOCUS_DOWN,View.FOCUS_LEFT,View.FOCUS_RIGHT}[key-19];
            next = current.focusSearch(direction);
            if (allowed(next) && next.getWindowId() == root.getWindowId()
                    && next.performAction(AccessibilityNodeInfo.ACTION_FOCUS)) return "已移动";
            if (current.isScrollable()) {
                int action = (key == 19 || key == 21) ? AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                                                      : AccessibilityNodeInfo.ACTION_SCROLL_FORWARD;
                if (current.performAction(action)) return "已滚动";
            }
            return "该方向没有可选项目";
        } finally {
            if (next != null) next.recycle();
            if (current != null) current.recycle();
            root.recycle();
        }
    }
}
