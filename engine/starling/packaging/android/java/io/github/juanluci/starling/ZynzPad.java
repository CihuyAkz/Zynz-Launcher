package io.github.juanluci.starling;

/**
 * Zynz Launcher: the overlay's virtual controller. The game reads it as a real controller
 * (android.rs, `zynz_pad`): call {@link #set} on each change of a button, stick or trigger.
 *
 * Buttons are the bits of {@link #SOUTH} and the rest, in the order of the game's pad buttons
 * (A, B, X, Y, LB, RB, LT, RT, Select, Start, LS, RS, D-pad up, down, left, right). Sticks go
 * from -1 to 1 with right and up positive, triggers from 0 to 1.
 */
public final class ZynzPad {
    public static final int SOUTH = 1, EAST = 1 << 1, WEST = 1 << 2, NORTH = 1 << 3,
            LB = 1 << 4, RB = 1 << 5, LT = 1 << 6, RT = 1 << 7, SELECT = 1 << 8, START = 1 << 9,
            LS = 1 << 10, RS = 1 << 11, UP = 1 << 12, DOWN = 1 << 13, LEFT = 1 << 14,
            RIGHT = 1 << 15;

    private static volatile boolean loaded = true;

    private ZynzPad() {
    }

    /** One report of the whole controller; false when the engine does not have the method. */
    public static boolean set(int buttons, float leftX, float leftY, float rightX, float rightY,
            float leftTrigger, float rightTrigger) {
        if (!loaded) {
            return false;
        }
        try {
            onPad(buttons, leftX, leftY, rightX, rightY, leftTrigger, rightTrigger);
            return true;
        } catch (UnsatisfiedLinkError e) {
            // An engine built before this method: the controls then stay off.
            loaded = false;
            return false;
        }
    }

    /** The overlay is up: the engine hides its own touch controls. False when the engine lacks it. */
    public static boolean overlay(boolean on) {
        if (!loaded) {
            return false;
        }
        try {
            onOverlay(on);
            return true;
        } catch (UnsatisfiedLinkError e) {
            loaded = false;
            return false;
        }
    }

    /** The player is in a world with no menu over it. True when the engine lacks the method (the overlay then stays up). */
    public static boolean inWorld() {
        try {
            return onInWorld();
        } catch (UnsatisfiedLinkError e) {
            return true;
        }
    }

    private static native boolean onInWorld();

    private static native void onOverlay(boolean on);

    private static native void onPad(int buttons, float leftX, float leftY, float rightX,
            float rightY, float leftTrigger, float rightTrigger);
}
