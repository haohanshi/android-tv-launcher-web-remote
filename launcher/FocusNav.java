package local.qing.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** Each service instance handles only the package approved for that service. */
public abstract class FocusNav extends AccessibilityService {
    private static final java.util.Map<String, FocusNav> services = new java.util.HashMap<>();
    protected abstract String target();
    @Override protected void onServiceConnected() { services.put(target(), this); }
    @Override public void onDestroy() {
        services.remove(target(), this);
        super.onDestroy();
    }
    @Override public void onInterrupt() {}
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // Query focus only on a paired key press, never from event contents.
    }

    private boolean allowed(AccessibilityNodeInfo node) {
        return node != null && target().equals(node.getPackageName()) && node.isEnabled();
    }

    static String navigate(int key) {
        for (FocusNav service : services.values()) {
            AccessibilityNodeInfo root = service.getRootInActiveWindow();
            if (root == null) continue;
            if (service.allowed(root)) return service.move(root, key);
            root.recycle();
        }
        return "请返回主页或启用对应的导航服务";
    }

    private String move(AccessibilityNodeInfo root, int key) {
        AccessibilityNodeInfo current = null, next = null;
        try {
            if (!allowed(root)) return "请先返回桌面";
            if (key == 4) return performGlobalAction(GLOBAL_ACTION_BACK) ? "已返回" : "无法返回";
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
