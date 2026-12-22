package com.potatomod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** /potatomod gui: drag the title and POV window, with an optional snap grid around the crosshair. */
public final class GuiScreen extends Screen {
    private enum Part { NONE, TITLE, POV }

    private Part dragging = Part.NONE;
    private double grabX, grabY;

    public GuiScreen() {
        super(Component.literal("PotatoMod GUI"));
    }

    private float titleWidth() {
        return font.width("Mage is At Core!") * PotatoMod.config.titleScale;
    }

    private Part partAt(double mx, double my) {
        Config c = PotatoMod.config;
        double tx = c.titleX * width, ty = c.titleY * height;
        if (Math.abs(mx - tx) <= titleWidth() / 2 && my >= ty && my <= ty + 9 * c.titleScale) return Part.TITLE;
        double px = c.povX * width, py = c.povY * height;
        if (c.povEnabled && Math.abs(mx - px) <= PovCamera.WIDTH * c.povScale / 2
                && my >= py && my <= py + PovCamera.HEIGHT * c.povScale) return Part.POV;
        return Part.NONE;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Config c = PotatoMod.config;
        if (c.grid) {
            int cx = width / 2, cy = height / 2;
            for (int x = cx % c.gridSize; x < width; x += c.gridSize) g.fill(x, 0, x + 1, height, 0x40FFFFFF);
            for (int y = cy % c.gridSize; y < height; y += c.gridSize) g.fill(0, y, width, y + 1, 0x40FFFFFF);
            g.fill(cx, 0, cx + 1, height, 0xC000FFFF);
            g.fill(0, cy, width, cy + 1, 0xC000FFFF);
            g.fill(cx - 5, cy, cx + 6, cy + 1, 0xFFFF2020);
            g.fill(cx, cy - 5, cx + 1, cy + 6, 0xFFFF2020);
        }
        Titles.draw(g, 0, "Mage", Classes.DungeonClass.MAGE.color, " is At Core!");
        PovCamera.render(g, delta, true);

        String[] help = {
                "Drag to move, scroll to resize, hold Shift to skip snapping",
                "G grid: " + onOff(c.grid) + "   [ ] grid size: " + c.gridSize,
                "P POV: " + onOff(c.povEnabled) + "   F fps: " + c.povFps + "   R resolution: "
                        + PovCamera.SIZES[Math.floorMod(c.povResolution, PovCamera.SIZES.length)][0] + " wide",
                "- = title time: " + c.titleSeconds + "s   S sound: " + onOff(c.sound),
        };
        for (int i = 0; i < help.length; i++) {
            g.text(font, help[i], (width - font.width(help[i])) / 2, height - 50 + i * 11, 0xFFFFFFFF, true);
        }
    }

    private static String onOff(boolean b) {
        return b ? "on" : "off";
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Config c = PotatoMod.config;
        dragging = partAt(event.x(), event.y());
        if (dragging == Part.NONE) return super.mouseClicked(event, doubleClick);
        grabX = event.x() - (dragging == Part.TITLE ? c.titleX : c.povX) * width;
        grabY = event.y() - (dragging == Part.TITLE ? c.titleY : c.povY) * height;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging == Part.NONE) return super.mouseDragged(event, dragX, dragY);
        Config c = PotatoMod.config;
        double x = event.x() - grabX, y = event.y() - grabY;
        boolean shift = minecraft.hasShiftDown();
        if (c.grid && !shift) {
            // grid lines start at the crosshair, so snapping can centre things exactly
            x = width / 2 + Math.round((x - width / 2) / c.gridSize) * c.gridSize;
            y = height / 2 + Math.round((y - height / 2) / c.gridSize) * c.gridSize;
        }
        float fx = (float) Math.clamp(x / width, 0, 1), fy = (float) Math.clamp(y / height, 0, 0.95);
        if (dragging == Part.TITLE) {
            c.titleX = fx;
            c.titleY = fy;
        } else {
            c.povX = fx;
            c.povY = fy;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = Part.NONE;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Config c = PotatoMod.config;
        float step = (float) Math.signum(vertical) * 0.1f;
        switch (partAt(mouseX, mouseY)) {
            case TITLE -> c.titleScale = Math.clamp(c.titleScale + step, 1f, 6f);
            case POV -> c.povScale = Math.clamp(c.povScale + step, 0.5f, 3f);
            case NONE -> { }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        Config c = PotatoMod.config;
        int key = event.key();
        if (key == InputConstants.KEY_G) c.grid = !c.grid;
        else if (key == InputConstants.KEY_P) c.povEnabled = !c.povEnabled;
        else if (key == InputConstants.KEY_S) c.sound = !c.sound;
        else if (key == InputConstants.KEY_F) c.povFps = c.povFps >= 60 ? 10 : c.povFps >= 30 ? 60 : c.povFps >= 20 ? 30 : 20;
        else if (key == InputConstants.KEY_R) c.povResolution = (c.povResolution + 1) % PovCamera.SIZES.length;
        else if (key == InputConstants.KEY_LBRACKET) c.gridSize = Math.max(5, c.gridSize - 5);
        else if (key == InputConstants.KEY_RBRACKET) c.gridSize = Math.min(60, c.gridSize + 5);
        else if (key == InputConstants.KEY_MINUS) c.titleSeconds = Math.max(2, c.titleSeconds - 1);
        else if (key == InputConstants.KEY_EQUALS) c.titleSeconds = Math.min(30, c.titleSeconds + 1);
        else return super.keyPressed(event);
        return true;
    }

    @Override
    public void removed() {
        PotatoMod.config.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
