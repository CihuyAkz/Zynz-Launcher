package io.github.juanluci.starling;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.InputQueue;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Zynz Launcher: real keyboard and mouse input for the Rust game, from the Zynz Compose overlay.
 *
 * The same way Cubiq Launcher's HorizonActivity does it: the overlay builds ordinary Android
 * {@link KeyEvent}s and mouse {@link MotionEvent}s and puts them into the NativeActivity's NDK
 * input queue, so the engine reads them exactly as it reads a physical keyboard and mouse
 * (android.rs, `key_input` and `motion_input`): no engine change and no virtual gamepad.
 * {@link StarlingActivity} hands over the queue (onInputQueueCreated/Destroyed).
 *
 * Route order, as in Cubiq: InputQueue.sendInputEvent, then InputQueue.nativeSend*, then the
 * window's own dispatch. Hidden APIs are reached by reflection; when none works {@link #available}
 * stays false and the overlay falls back to {@link ZynzPad}.
 *
 * NOT TESTED ON A DEVICE.
 */
public final class ZynzInputInjector {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object LOCK = new Object();

    private static volatile InputQueue queue;
    private static boolean reflected;
    private static Method sendInputEvent;
    private static Object finishedProxy;
    private static Field ptrField;
    private static Method nativeSendKey;
    private static Method nativeSendMotion;
    private static volatile boolean broken;

    private static int buttons;
    private static long downTime;

    private ZynzInputInjector() {
    }

    // ----- queue lifecycle (StarlingActivity) -----

    static void setQueue(InputQueue q) {
        queue = q;
        broken = false;
    }

    static void clearQueue(InputQueue q) {
        if (queue == q) {
            queue = null;
        }
    }

    /** True when an input queue is held and no route has failed. */
    public static boolean available() {
        return queue != null && !broken;
    }

    // ----- public API (called on any thread, by reflection from the Zynz module) -----

    /** One key, by Android key code (KeyEvent.KEYCODE_*). */
    public static boolean key(int androidKeyCode, boolean down) {
        if (androidKeyCode <= KeyEvent.KEYCODE_UNKNOWN || androidKeyCode > KeyEvent.getMaxKeyCode()) {
            return false;
        }
        long now = SystemClock.uptimeMillis();
        KeyEvent e = new KeyEvent(now, now, down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP,
                androidKeyCode, 0, 0, -1, 0, 0, InputDevice.SOURCE_KEYBOARD);
        return post(e);
    }

    /** A mouse button, by MotionEvent.BUTTON_* (1 left, 2 right, 4 middle). */
    public static boolean mouseButton(int button, boolean down) {
        synchronized (LOCK) {
            buttons = down ? (buttons | button) : (buttons & ~button);
        }
        return mouse(MotionEvent.ACTION_MOVE, 0f, 0f, 0f, 0f);
    }

    /** Mouse movement in pixels, right and down positive (the captured pointer's relative axes). */
    public static boolean mouseMove(float dx, float dy) {
        if (dx == 0f && dy == 0f) {
            return true;
        }
        return mouse(MotionEvent.ACTION_MOVE, dx, dy, 0f, 0f);
    }

    /** The wheel in lines, right and up positive. */
    public static boolean scroll(float h, float v) {
        return mouse(MotionEvent.ACTION_SCROLL, 0f, 0f, h, v);
    }

    /** A touch the overlay did not take (the engine's own menus), passed on as a plain touch-screen event. */
    public static boolean touch(MotionEvent src) {
        if (!available()) {
            return false;
        }
        MotionEvent copy = MotionEvent.obtain(src);
        copy.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        return post(copy);
    }

    /** Lets go of every key and button the overlay holds (menu opened, overlay hidden). */
    public static void releaseMouse() {
        int held;
        synchronized (LOCK) {
            held = buttons;
            buttons = 0;
        }
        if (held != 0) {
            mouse(MotionEvent.ACTION_MOVE, 0f, 0f, 0f, 0f);
        }
    }

    // ----- building events -----

    private static boolean mouse(int action, float x, float y, float h, float v) {
        long now = SystemClock.uptimeMillis();
        int held;
        synchronized (LOCK) {
            held = buttons;
            if (downTime == 0L) {
                downTime = now;
            }
        }
        MotionEvent.PointerProperties props = new MotionEvent.PointerProperties();
        props.id = 0;
        props.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = x;
        coords.y = y;
        coords.setAxisValue(MotionEvent.AXIS_HSCROLL, h);
        coords.setAxisValue(MotionEvent.AXIS_VSCROLL, v);
        // SOURCE_MOUSE_RELATIVE: the captured pointer's events, whose x and y are the movement.
        MotionEvent e = MotionEvent.obtain(downTime, now, action, 1,
                new MotionEvent.PointerProperties[] {props},
                new MotionEvent.PointerCoords[] {coords},
                0, held, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE_RELATIVE, 0);
        return post(e);
    }

    // ----- delivery -----

    private static boolean post(InputEvent event) {
        if (!available()) {
            return false;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return deliver(event);
        }
        MAIN.post(() -> deliver(event));
        return true;
    }

    private static boolean deliver(InputEvent event) {
        InputQueue q = queue;
        if (q == null) {
            return false;
        }
        reflect();
        if (sendInputEvent != null && finishedProxy != null) {
            try {
                sendInputEvent.invoke(q, copy(event), null, false, finishedProxy);
                return true;
            } catch (Throwable ignored) {
                // fall through to the native route
            }
        }
        try {
            long ptr = ptrField == null ? 0L : ptrField.getLong(q);
            if (ptr != 0L) {
                if (event instanceof KeyEvent && nativeSendKey != null) {
                    nativeSendKey.invoke(null, ptr, new KeyEvent((KeyEvent) event), false);
                    return true;
                }
                if (event instanceof MotionEvent && nativeSendMotion != null) {
                    nativeSendMotion.invoke(null, ptr, MotionEvent.obtain((MotionEvent) event));
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // no route left
        }
        broken = true;
        android.util.Log.w("ZynzInput", "no route to the input queue: sendInputEvent=" + (sendInputEvent != null)
                + " mPtr=" + (ptrField != null) + " nativeKey=" + (nativeSendKey != null));
        return false;
    }

    private static InputEvent copy(InputEvent event) {
        if (event instanceof MotionEvent) {
            return MotionEvent.obtain((MotionEvent) event);
        }
        return new KeyEvent((KeyEvent) event);
    }

    private static synchronized void reflect() {
        if (reflected) {
            return;
        }
        reflected = true;
        Class<?> iq = InputQueue.class;
        try {
            Class<?> cb = Class.forName("android.view.InputQueue$FinishedInputEventCallback");
            sendInputEvent = iq.getDeclaredMethod("sendInputEvent", InputEvent.class, Object.class,
                    boolean.class, cb);
            sendInputEvent.setAccessible(true);
            finishedProxy = Proxy.newProxyInstance(cb.getClassLoader(), new Class<?>[] {cb},
                    (proxy, method, args) -> null);
        } catch (Throwable t) {
            sendInputEvent = null;
        }
        try {
            ptrField = iq.getDeclaredField("mPtr");
            ptrField.setAccessible(true);
            nativeSendKey = iq.getDeclaredMethod("nativeSendKeyEvent", long.class, KeyEvent.class,
                    boolean.class);
            nativeSendKey.setAccessible(true);
            nativeSendMotion = iq.getDeclaredMethod("nativeSendMotionEvent", long.class,
                    MotionEvent.class);
            nativeSendMotion.setAccessible(true);
        } catch (Throwable t) {
            // the sendInputEvent route may still work
        }
    }
}
