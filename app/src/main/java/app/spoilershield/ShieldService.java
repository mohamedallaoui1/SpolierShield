package app.spoilershield;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class ShieldService extends AccessibilityService {
    /** Shortest gap between two scans while the screen keeps changing. */
    private static final long SCAN_GAP_MS = 40;
    /** One more look after things stop moving. */
    private static final long SETTLE_MS = 250;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean scanQueued = new AtomicBoolean();
    private final Runnable scanTask = () -> {
        scanQueued.set(false);
        scan();
    };
    private final Runnable settleTask = this::scan;
    private final SharedPreferences.OnSharedPreferenceChangeListener onPrefs = (p, key) -> loadSettings();

    /** This app's own screen only covers its test line. */
    private final WordMatcher testLine = new WordMatcher("doomsday");

    private HandlerThread thread;
    private Handler worker;
    private CoverView coverView;
    private volatile WordMatcher matcher;
    private volatile boolean active;
    private volatile boolean neighbours;

    @Override
    protected void onServiceConnected() {
        stopShield();
        thread = new HandlerThread("scan");
        thread.start();
        worker = new Handler(thread.getLooper());
        scanQueued.set(false);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                // Touches pass through, so you can scroll past a cover.
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 30) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        coverView = new CoverView(this);
        getSystemService(WindowManager.class).addView(coverView, lp);

        Prefs.get(this).registerOnSharedPreferenceChangeListener(onPrefs);
        loadSettings();
    }

    private void loadSettings() {
        matcher = new WordMatcher(Prefs.words(this));
        neighbours = Prefs.neighbours(this);
        active = Prefs.active(this);
        requestScan();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (active) requestScan();
    }

    private void requestScan() {
        if (worker == null) return;
        if (scanQueued.compareAndSet(false, true)) worker.postDelayed(scanTask, SCAN_GAP_MS);
        worker.removeCallbacks(settleTask);
        worker.postDelayed(settleTask, SETTLE_MS);
    }

    /** Runs on the worker thread. */
    private void scan() {
        List<Rect> covers = new ArrayList<>();
        if (active) {
            try {
                collect(covers);
            } catch (RuntimeException e) {
                // Another app's screen can vanish mid-scan; the next event scans again.
                Log.w("SpoilerShield", "Scan skipped", e);
                return;
            }
        }
        main.post(() -> {
            if (coverView != null) coverView.show(covers);
        });
    }

    private void collect(List<Rect> covers) {
        Point size = new Point();
        getSystemService(WindowManager.class).getDefaultDisplay().getRealSize(size);
        int keyboardTop = size.y;

        for (AccessibilityWindowInfo window : getWindows()) {
            Rect frame = new Rect();
            window.getBoundsInScreen(frame);
            int type = window.getType();
            if (type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                if (!frame.isEmpty()) keyboardTop = Math.min(keyboardTop, frame.top);
                continue;
            }
            if (type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue;
            AccessibilityNodeInfo root = window.getRoot();
            if (root == null) continue;

            boolean ownScreen = getPackageName().contentEquals(
                    root.getPackageName() == null ? "" : root.getPackageName());
            for (Rect r : new ScreenScanner(ownScreen ? testLine : matcher, size.y, neighbours, ownScreen).scan(root)) {
                if (frame.isEmpty() || r.intersect(frame)) covers.add(r);
            }
        }
        // Keep the keyboard usable.
        for (int i = covers.size() - 1; i >= 0; i--) {
            Rect r = covers.get(i);
            r.bottom = Math.min(r.bottom, keyboardTop);
            if (r.isEmpty()) covers.remove(i);
        }
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        stopShield();
        super.onDestroy();
    }

    private void stopShield() {
        Prefs.get(this).unregisterOnSharedPreferenceChangeListener(onPrefs);
        if (thread != null) thread.quitSafely();
        thread = null;
        worker = null;
        if (coverView != null) getSystemService(WindowManager.class).removeView(coverView);
        coverView = null;
    }
}
