package me.ronaldi2001.morecreativesections.gui;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

// Changes the mouse cursor over things which can be clicked or are being dragged. Vanilla has nothing for this in this
// version, so it is asked of GLFW directly. Screens using it have to put the arrow back when they are removed.
public final class Cursor {

    // GLFW's shapes, with 0 standing for the usual arrow.
    private static final int ARROW = 0;
    private static final Map<Integer, Long> CREATED = new HashMap<>();
    private static int current = ARROW;

    private Cursor() {
    }

    public static void setPointing(boolean pointing) {

        set(pointing ? GLFW.GLFW_HAND_CURSOR : ARROW);
    }

    // The four way arrow shown while something is being dragged.
    public static void setMoving() {

        set(GLFW.GLFW_RESIZE_ALL_CURSOR);
    }

    // A shape the system does not have comes out as 0, which is the usual arrow.
    private static void set(int shape) {

        if (shape == current) {
            return;
        }
        current = shape;
        final long cursor = shape == ARROW ? 0 : CREATED.computeIfAbsent(shape, GLFW::glfwCreateStandardCursor);
        GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), cursor);
    }
}
