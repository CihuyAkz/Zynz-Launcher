package io.github.juanluci.starling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Zynz Launcher: Zynz's touch controls and menu over the Rust game.
 *
 * Everything is drawn here, and the game gets it as a controller ({@link ZynzPad}): the left
 * stick walks, the look area is the right stick, the buttons are A (jump), B (sneak), Y
 * (inventory), the triggers (attack, use), the bumpers (hotbar) and Start (pause). While it is
 * up the engine hides its own touch controls (ZynzPad.overlay).
 *
 * Each group is its own small popup window: the game's window belongs to native code, and only
 * the popups' areas take touches. The hamburger opens a menu to the Zynz launcher's screens (the
 * launcher is another process: the game stays where it is and the launcher's Rust button comes
 * back to it) and to "Kembali ke Zynz", which leaves the game.
 *
 * NOT TESTED ON A DEVICE: the button layout follows Bedrock's controller defaults, which this
 * game's pad bindings may not all match.
 */
final class ZynzGameOverlay {
    /** The launcher's screens the menu opens (MainActivity.EXTRA_OPEN_SCREEN). */
    static final String EXTRA_OPEN_SCREEN = "zynz_open_screen";

    private static final int ACCENT = 0xFF7C5CFF;

    private final Activity activity;
    private final float dp;
    private final List<PopupWindow> popups = new ArrayList<>();
    private PopupWindow menu;
    private boolean shown;
    /** The real Zynz control layer (RustControlHost, Zynz module), by reflection; null when not used. */
    private Object realControls;
    /** True when the Zynz Compose layer is mounted (it then has the menu ball and the Game Menu). */
    private boolean hostMounted;

    // The controller as the game reads it.
    private int buttons;
    private float lx, ly, rx, ry, lt, rt;

    ZynzGameOverlay(Activity activity) {
        this.activity = activity;
        this.dp = activity.getResources().getDisplayMetrics().density;
    }

    void show() {
        if (shown || activity.getWindow().getDecorView().getWindowToken() == null) {
            return;
        }
        try {
            shown = true;
            ZynzPad.overlay(true);
            // Zynz's own Compose layer (controls, menu ball, Game Menu, control editor: the same pieces the Java
            // game uses). Only when it cannot be mounted does this file draw its own ball and menu.
            boolean controls = showRealControls();
            if (!hostMounted) {
                openBall();
            }
            if (controls) {
                return;
            }
            DisplayMetrics m = activity.getResources().getDisplayMetrics();
            int screenW = Math.round(m.widthPixels / dp), screenH = Math.round(m.heightPixels / dp);

            // Left: the walking stick. Full push sprints (the left stick's click).
            open(new Stick(activity, false), 170, 170, Gravity.BOTTOM | Gravity.START, 24, 24);

            // Right: the look area, above the buttons and below the top row.
            int lookH = Math.max(120, screenH - 64 - 200);
            open(new Stick(activity, true), Math.max(180, screenW * 40 / 100), lookH,
                    Gravity.TOP | Gravity.END, 0, 64);

            // Right-bottom buttons.
            open(new Pad(activity, "Lompat", ZynzPad.SOUTH, 0), 80, 80, Gravity.BOTTOM | Gravity.END, 24, 24);
            open(new Pad(activity, "Sneak", ZynzPad.EAST, 0), 60, 60, Gravity.BOTTOM | Gravity.END, 112, 24);
            open(new Pad(activity, "Serang", 0, 1), 72, 72, Gravity.BOTTOM | Gravity.END, 24, 112);
            open(new Pad(activity, "Pakai", 0, 2), 60, 60, Gravity.BOTTOM | Gravity.END, 106, 112);

            // Top row: pause and inventory at the right, the hotbar at the middle (the menu ball opens the menu).
            open(new Pad(activity, "Jeda", ZynzPad.START, 0), 56, 40, Gravity.TOP | Gravity.END, 16, 12);
            open(new Pad(activity, "Inv", ZynzPad.NORTH, 0), 48, 40, Gravity.TOP | Gravity.END, 80, 12);
            open(new Pad(activity, "\u25C0", ZynzPad.LB, 0), 52, 40, Gravity.TOP | Gravity.CENTER_HORIZONTAL, -34, 12);
            open(new Pad(activity, "\u25B6", ZynzPad.RB, 0), 52, 40, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 34, 12);
        } catch (RuntimeException e) {
            hide();
        }
    }

    /**
     * The Zynz launcher's own control layer (the layout the player picked in Zynz) over the game. Called
     * by reflection: this file is also built without the Zynz module. False when it is not there or the
     * player has no valid control layout; then the plain controls below are used.
     */
    private boolean showRealControls() {
        try {
            Class<?> host = Class.forName("com.movtery.zalithlauncher.game.horizon.RustControlHost");
            Object controls = host.getConstructor(Activity.class, Runnable.class)
                    .newInstance(activity, new Runnable() {
                        @Override public void run() {
                            toggleMenu();
                        }
                    });
            // The Game Menu's "log" button shows this game process's log.
            host.getMethod("setOnLogs", Runnable.class).invoke(controls, new Runnable() {
                @Override public void run() {
                    showLogs();
                }
            });
            boolean hasControls = Boolean.TRUE.equals(host.getMethod("show").invoke(controls));
            realControls = controls;
            hostMounted = true;
            return hasControls;
        } catch (Throwable t) {
            realControls = null;
            hostMounted = false;
            return false;
        }
    }

    void hide() {
        if (realControls != null) {
            try {
                realControls.getClass().getMethod("hide").invoke(realControls);
            } catch (Throwable ignored) {
            }
            realControls = null;
        }
        if (shown) {
            buttons = 0;
            lx = ly = rx = ry = lt = rt = 0;
            push();
            ZynzPad.overlay(false);
        }
        shown = false;
        hostMounted = false;
        ui.removeCallbacks(refreshBall);
        ballText = null;
        ball = null;
        closeMenu();
        for (PopupWindow popup : popups) {
            try {
                popup.dismiss();
            } catch (RuntimeException ignored) {
            }
        }
        popups.clear();
    }

    private void open(View view, int w, int h, int gravity, int x, int y) {
        PopupWindow popup = new PopupWindow(view, px(w), px(h), false);
        popup.setClippingEnabled(false);
        popup.setTouchable(true);
        // With a side gravity x and y are margins from that side; at the middle, x is a shift.
        popup.showAtLocation(activity.getWindow().getDecorView(), gravity, px(x), px(y));
        popups.add(popup);
    }

    private int px(int dips) {
        return Math.round(dips * dp);
    }

    private void push() {
        ZynzPad.set(buttons, lx, ly, rx, ry, lt, rt);
    }

    private void setButton(int mask, boolean on) {
        buttons = on ? buttons | mask : buttons & ~mask;
        push();
    }

    // ----- the menu -----

    private void toggleMenu() {
        if (menu != null) {
            closeMenu();
            return;
        }
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackgroundColor(0xE61B1B24);
        int pad = px(12);
        column.setPadding(pad, pad, pad, pad);
        // The in-game part of the menu, like Cubiq's Game Menu.
        column.addView(header("GAME"));
        column.addView(entry("Kembali ke Game", new Runnable() {
            @Override public void run() {
                closeMenu();
            }
        }));
        column.addView(entry("Lihat Log", new Runnable() {
            @Override public void run() {
                closeMenu();
                showLogs();
            }
        }));
        column.addView(entry("Edit / Ganti Layout Kontrol", new Runnable() {
            @Override public void run() {
                closeMenu();
                openLauncher("settings_control_manager");
            }
        }));
        column.addView(entry("Paksa Tutup", new Runnable() {
            @Override public void run() {
                closeMenu();
                confirmForceClose();
            }
        }));
        column.addView(entry("Kembali ke Zynz", new Runnable() {
            @Override public void run() {
                closeMenu();
                confirmLeave();
            }
        }));
        // The list is short now; it still scrolls if the screen is very small.
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(column);
        int screenH = activity.getResources().getDisplayMetrics().heightPixels;
        column.measure(View.MeasureSpec.makeMeasureSpec(px(220), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int menuH = Math.min(column.getMeasuredHeight(), screenH - px(76));
        menu = new PopupWindow(scroll, px(220), menuH, false);
        menu.setClippingEnabled(false);
        menu.showAtLocation(activity.getWindow().getDecorView(), Gravity.TOP | Gravity.END,
                px(16), px(60));
    }

    private TextView header(String label) {
        TextView t = new TextView(activity);
        t.setText(label);
        t.setTextColor(ACCENT);
        t.setTextSize(11);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(px(8), px(14), px(8), px(4));
        return t;
    }

    private TextView entry(String label, final Runnable action) {
        TextView t = new TextView(activity);
        t.setText(label);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(15);
        t.setPadding(px(8), px(12), px(8), px(12));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                action.run();
            }
        });
        return t;
    }

    private void closeMenu() {
        if (menu != null) {
            try {
                menu.dismiss();
            } catch (RuntimeException ignored) {
            }
            menu = null;
        }
    }

    /** The launcher at one of its screens; the game keeps running in its own process. */
    private void openLauncher(String screen) {
        Intent intent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
        if (intent == null) {
            return;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(EXTRA_OPEN_SCREEN, screen);
        try {
            activity.startActivity(intent);
        } catch (RuntimeException ignored) {
        }
    }

    private void confirmLeave() {
        new AlertDialog.Builder(activity)
                .setTitle("Kembali ke Zynz?")
                .setMessage("Game ditutup. Dunia disimpan saat game keluar dari layar.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Kembali", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        openLauncher("home");
                        activity.finish();
                    }
                })
                .show();
    }

    // ----- the floating menu ball (Cubiq's draggable menu button) -----

    private static final String PREFS = "zynz_game_menu";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private PopupWindow ball;
    private TextView ballText;
    private int ballX, ballY;

    private final Runnable refreshBall = new Runnable() {
        @Override public void run() {
            if (ballText != null) {
                ballText.setText("\u2699  " + usedMemoryMb() + " MB");
                ui.postDelayed(this, 2000L);
            }
        }
    };

    /** Memory this game process uses (PSS), in MB. */
    private int usedMemoryMb() {
        try {
            Debug.MemoryInfo info = new Debug.MemoryInfo();
            Debug.getMemoryInfo(info);
            return info.getTotalPss() / 1024;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Draggable ball with the RAM use; a tap opens the menu. The place is remembered. Default: top middle. */
    private void openBall() {
        final DisplayMetrics m = activity.getResources().getDisplayMetrics();
        final int w = px(96), h = px(34);
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        ballX = clamp(prefs.getInt("x", (m.widthPixels - w) / 2), 0, Math.max(0, m.widthPixels - w));
        ballY = clamp(prefs.getInt("y", px(8)), 0, Math.max(0, m.heightPixels - h));

        final Ball view = new Ball(activity, m.widthPixels - w, m.heightPixels - h);
        ballText = view;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xCC1B1B24);
        bg.setCornerRadius(px(17));
        bg.setStroke(px(2), ACCENT);
        view.setBackground(bg);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(12);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setGravity(Gravity.CENTER);
        view.setText("\u2699  " + usedMemoryMb() + " MB");

        PopupWindow popup = new PopupWindow(view, w, h, false);
        popup.setClippingEnabled(false);
        popup.setTouchable(true);
        popup.showAtLocation(activity.getWindow().getDecorView(), Gravity.TOP | Gravity.LEFT, ballX, ballY);
        popups.add(popup);
        ball = popup;
        ui.removeCallbacks(refreshBall);
        ui.postDelayed(refreshBall, 2000L);
    }

    private final class Ball extends TextView {
        private final int maxX, maxY;
        private float downX, downY;
        private int startX, startY;
        private boolean dragging;

        Ball(Context context, int maxX, int maxY) {
            super(context);
            this.maxX = Math.max(0, maxX);
            this.maxY = Math.max(0, maxY);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startX = ballX;
                    startY = ballY;
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!dragging && Math.hypot(dx, dy) > 8 * dp) {
                        dragging = true;
                    }
                    if (dragging && ball != null) {
                        ballX = clamp(Math.round(startX + dx), 0, maxX);
                        ballY = clamp(Math.round(startY + dy), 0, maxY);
                        ball.update(ballX, ballY, -1, -1);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                                .putInt("x", ballX).putInt("y", ballY).apply();
                    } else {
                        toggleMenu();
                    }
                    return true;
                default:
                    return true;
            }
        }
    }

    // ----- logs and force close (Cubiq's "View Logs" and "Force Close") -----

    private void showLogs() {
        final TextView text = new TextView(activity);
        text.setTypeface(Typeface.MONOSPACE);
        text.setTextSize(10);
        text.setTextColor(0xFFFFFFFF);
        text.setPadding(px(8), px(8), px(8), px(8));
        text.setText("Memuat log...");
        final ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(0xFF111116);
        scroll.addView(text);
        new AlertDialog.Builder(activity)
                .setTitle("Log game")
                .setView(scroll)
                .setPositiveButton("Tutup", null)
                .show();
        new Thread(new Runnable() {
            @Override public void run() {
                final String log = readLog();
                ui.post(new Runnable() {
                    @Override public void run() {
                        text.setText(log);
                        scroll.post(new Runnable() {
                            @Override public void run() {
                                scroll.fullScroll(View.FOCUS_DOWN);
                            }
                        });
                    }
                });
            }
        }).start();
    }

    /** The last lines of this game process's own log (an app may read its own log). */
    private String readLog() {
        try {
            Process p = new ProcessBuilder("logcat", "-d", "-t", "400",
                    "--pid=" + android.os.Process.myPid()).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            r.close();
            p.destroy();
            return sb.length() == 0 ? "(log kosong)" : sb.toString();
        } catch (Exception e) {
            return "Gagal membaca log: " + e;
        }
    }

    /** Stops the game process only: the launcher is another process and keeps running. */
    private void confirmForceClose() {
        new AlertDialog.Builder(activity)
                .setTitle("Paksa tutup game?")
                .setMessage("Game dihentikan paksa. Progres yang belum disimpan hilang.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Paksa Tutup", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        activity.finishAndRemoveTask();
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                })
                .show();
    }

    // ----- the controls -----

    private static Paint paint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /**
     * A button. {@code mask} is a ZynzPad bit, 0 for none; {@code trigger} 1 is the right trigger
     * and 2 the left; {@code mask} -1 is the hamburger.
     */
    private final class Pad extends View {
        private final String label;
        private final int mask, trigger;
        private boolean held;
        private final Paint fill = paint(0x66000000), edge = paint(0xCCFFFFFF), text = paint(0xFFFFFFFF);

        Pad(Context context, String label, int mask, int trigger) {
            super(context);
            this.label = label;
            this.mask = mask;
            this.trigger = trigger;
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(2 * dp);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(Typeface.DEFAULT_BOLD);
            text.setTextSize(13 * dp);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            fill.setColor(held ? ACCENT : 0x66000000);
            float r = Math.min(getWidth(), getHeight()) / 2f;
            RectF box = new RectF(2 * dp, 2 * dp, getWidth() - 2 * dp, getHeight() - 2 * dp);
            canvas.drawRoundRect(box, r, r, fill);
            canvas.drawRoundRect(box, r, r, edge);
            canvas.drawText(label, getWidth() / 2f, getHeight() / 2f + 4.5f * dp, text);
        }

        private void press(boolean on) {
            if (held == on) {
                return;
            }
            held = on;
            invalidate();
            if (mask == -1) {
                if (on) {
                    toggleMenu();
                }
            } else if (trigger == 1) {
                rt = on ? 1f : 0f;
                push();
            } else if (trigger == 2) {
                lt = on ? 1f : 0f;
                push();
            } else {
                setButton(mask, on);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    press(true);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    press(false);
                    return true;
                default:
                    return true;
            }
        }
    }

    /**
     * A floating stick: where the thumb lands is the centre, and how far it goes from there is
     * the push. The left one walks (a full push sprints); the right one (the look area) turns.
     */
    private final class Stick extends View {
        private final boolean look;
        private float cx, cy, tx, ty;
        private boolean touching;
        private final Paint base = paint(0x44000000), ring = paint(0x99FFFFFF), knob = paint(0xAA7C5CFF);

        Stick(Context context, boolean look) {
            super(context);
            this.look = look;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(2 * dp);
        }

        private float radius() {
            return (look ? 56 : 62) * dp;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!look) {
                float ox = getWidth() / 2f, oy = getHeight() / 2f, r = Math.min(ox, oy) - 2 * dp;
                canvas.drawCircle(ox, oy, r, base);
                canvas.drawCircle(ox, oy, r, ring);
                canvas.drawCircle(touching ? tx : ox, touching ? ty : oy, r * 0.38f, knob);
            } else if (touching) {
                canvas.drawCircle(cx, cy, radius(), base);
                canvas.drawCircle(cx, cy, radius(), ring);
                canvas.drawCircle(tx, ty, radius() * 0.4f, knob);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    // The walking stick is fixed in its popup; the look one starts where it lands.
                    cx = look ? e.getX() : getWidth() / 2f;
                    cy = look ? e.getY() : getHeight() / 2f;
                    touching = true;
                    // fall through
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getX() - cx, dy = e.getY() - cy;
                    float max = look ? radius() : Math.min(getWidth(), getHeight()) / 2f * 0.62f;
                    float len = (float) Math.hypot(dx, dy);
                    if (len > max) {
                        dx = dx / len * max;
                        dy = dy / len * max;
                    }
                    tx = cx + dx;
                    ty = cy + dy;
                    float x = dx / max, y = -dy / max; // up positive
                    if (look) {
                        rx = x;
                        ry = y;
                    } else {
                        lx = x;
                        ly = y;
                        buttons = (Math.hypot(x, y) > 0.93) ? buttons | ZynzPad.LS : buttons & ~ZynzPad.LS;
                    }
                    push();
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    touching = false;
                    if (look) {
                        rx = ry = 0;
                    } else {
                        lx = ly = 0;
                        buttons &= ~ZynzPad.LS;
                    }
                    push();
                    invalidate();
                    return true;
                default:
                    return true;
            }
        }
    }
}
