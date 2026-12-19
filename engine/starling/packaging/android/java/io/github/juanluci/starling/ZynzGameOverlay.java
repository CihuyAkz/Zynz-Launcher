package io.github.juanluci.starling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.PopupWindow;
import android.widget.TextView;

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
            if (showRealControls()) {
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

            // Top row: the hamburger, pause and inventory at the right, the hotbar at the middle.
            open(new Pad(activity, "\u2630", -1, 0), 48, 40, Gravity.TOP | Gravity.END, 16, 12);
            open(new Pad(activity, "Jeda", ZynzPad.START, 0), 56, 40, Gravity.TOP | Gravity.END, 72, 12);
            open(new Pad(activity, "Inv", ZynzPad.NORTH, 0), 48, 40, Gravity.TOP | Gravity.END, 136, 12);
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
            if (!Boolean.TRUE.equals(host.getMethod("show").invoke(controls))) {
                return false;
            }
            realControls = controls;
            // A layout without a "menu" button still needs a way to the navigation: a small hamburger.
            if (!Boolean.TRUE.equals(host.getMethod("hasMenuButton").invoke(controls))) {
                open(new Pad(activity, "\u2630", -1, 0), 48, 40, Gravity.TOP | Gravity.END, 16, 12);
            }
            return true;
        } catch (Throwable t) {
            realControls = null;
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
        // Every navigation entry of the Zynz launcher: {label, screen} or {section header, null}.
        String[][] items = {
                {"UTAMA", null},
                {"Beranda Zynz", "home"}, {"ZynzTify", "zynztify"}, {"Versi", "versions"},
                {"Akun", "accounts"}, {"Multiplayer", "multiplayer"},
                {"UNDUH", null},
                {"Game", "download"}, {"Mod", "download_mods"}, {"Modpack", "download_modpacks"},
                {"Resource Pack", "download_resourcepacks"}, {"Shader", "download_shaders"},
                {"Dunia", "download_saves"}, {"Cari berdasarkan ID", "download_id"},
                {"Favorit", "download_favorites"},
                {"PENGATURAN", null},
                {"Renderer", "settings_renderer"}, {"Game", "settings_game"},
                {"Kontrol", "settings_control"}, {"Gamepad", "settings_gamepad"},
                {"Launcher", "settings_launcher"}, {"Java", "settings_java"},
                {"Manajer Kontrol", "settings_control_manager"}, {"Tentang", "settings_about"},
        };
        for (final String[] item : items) {
            if (item[1] == null) {
                column.addView(header(item[0]));
                continue;
            }
            column.addView(entry(item[0], new Runnable() {
                @Override public void run() {
                    closeMenu();
                    openLauncher(item[1]);
                }
            }));
        }
        column.addView(entry("Kembali ke Zynz", new Runnable() {
            @Override public void run() {
                closeMenu();
                confirmLeave();
            }
        }));
        // The list is long: it scrolls inside the screen's height.
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(column);
        int screenH = activity.getResources().getDisplayMetrics().heightPixels;
        menu = new PopupWindow(scroll, px(220), screenH - px(76), false);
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
