package com.vankedisi;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.hardware.input.InputManager;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.*;
import rikka.shizuku.Shizuku;

public class CatService extends AccessibilityService implements InputManager.InputDeviceListener {
    CatView cat;
    WindowManager.LayoutParams lp;
    SharedPreferences prefs;
    boolean eatK;
    volatile Process proc;
    final Shizuku.OnBinderReceivedListener onBinder = this::startMouse;
    final Shizuku.OnRequestPermissionResultListener onPerm = (c, r) -> startMouse();
    final SharedPreferences.OnSharedPreferenceChangeListener onPref = (s, k) -> {
        place();
        getSystemService(WindowManager.class).updateViewLayout(cat, lp);
    };

    @Override protected void onServiceConnected() {
        cat = new CatView(this);
        prefs = getSharedPreferences("ayar", MODE_PRIVATE);
        lp = new WindowManager.LayoutParams(0, 0,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        place();
        getSystemService(WindowManager.class).addView(cat, lp);
        prefs.registerOnSharedPreferenceChangeListener(onPref);
        getSystemService(InputManager.class).registerInputDeviceListener(this, null);
        Shizuku.addRequestPermissionResultListener(onPerm);
        Shizuku.addBinderReceivedListenerSticky(onBinder);
    }

    void place() {
        float d = getResources().getDisplayMetrics().density
            * new float[]{0.7f, 1f, 1.3f}[prefs.getInt("boyut", 1)];
        lp.width = (int) (300 * d);
        lp.height = (int) (270 * d);
        lp.gravity = new int[]{
            Gravity.BOTTOM | Gravity.RIGHT, Gravity.BOTTOM | Gravity.LEFT,
            Gravity.TOP | Gravity.LEFT, Gravity.TOP | Gravity.RIGHT
        }[prefs.getInt("kose", 0)];
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        if (cat == null) return false;
        boolean press = e.getAction() == KeyEvent.ACTION_DOWN;
        if (e.getKeyCode() == KeyEvent.KEYCODE_K) {
            if (press && e.isCtrlPressed() && e.isAltPressed()) {
                if (e.getRepeatCount() == 0)
                    cat.setVisibility(cat.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE);
                eatK = true;
                return true;
            }
            if (!press && eatK) {
                eatK = false;
                return true;
            }
        }
        cat.key(e.getScanCode(), press, e.getRepeatCount() > 0);
        return false;
    }

    void startMouse() {
        stopMouse();
        try {
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != 0) return;
            Method m = Shizuku.class.getDeclaredMethod("newProcess",
                String[].class, String[].class, String.class);
            m.setAccessible(true);
            String[] cmd = {"sh", "-c", "for f in /dev/input/event*; do cat $f & done; wait"};
            Process p = (Process) m.invoke(null, cmd, null, null);
            proc = p;
            new Thread(() -> read(p)).start();
        } catch (Exception ignored) { }
    }

    void read(Process p) {
        boolean x64 = android.os.Process.is64Bit();
        byte[] buf = new byte[x64 ? 24 : 16];
        int o = x64 ? 16 : 8;
        try (DataInputStream in = new DataInputStream(p.getInputStream())) {
            while (proc == p) {
                in.readFully(buf);
                ByteBuffer b = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
                int type = b.getShort(o), code = b.getShort(o + 2), val = b.getInt(o + 4);
                if (type == 2 && code == 0) cat.post(() -> cat.move(val, 0));
                if (type == 2 && code == 1) cat.post(() -> cat.move(0, val));
                if (type == 2 && code == 8) cat.post(() -> cat.move(0, 0));
                if (type == 1 && code >= 272 && code <= 274)
                    cat.post(() -> cat.button(code - 272, val != 0));
            }
        } catch (IOException ignored) { }
    }

    void stopMouse() {
        Process p = proc;
        proc = null;
        if (p != null) p.destroy();
    }

    @Override public void onInputDeviceAdded(int id) { startMouse(); }
    @Override public void onInputDeviceRemoved(int id) { startMouse(); }
    @Override public void onInputDeviceChanged(int id) { }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        stopMouse();
        Shizuku.removeBinderReceivedListener(onBinder);
        Shizuku.removeRequestPermissionResultListener(onPerm);
        getSystemService(InputManager.class).unregisterInputDeviceListener(this);
        if (cat != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(onPref);
            getSystemService(WindowManager.class).removeView(cat);
        }
        super.onDestroy();
    }
}
