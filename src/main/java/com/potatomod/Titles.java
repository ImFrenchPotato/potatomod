package com.potatomod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Callout lines. Each player has their own line, so one call never hides another. */
public final class Titles {
    private record Line(String player, String who, int whoColor, String rest, long expires) {}

    private static final List<Line> LINES = new ArrayList<>();
    private static final int REST_COLOR = 0xFFAAAA33;

    public static void add(String player, String location) {
        Classes.DungeonClass c = Classes.of(player);
        LINES.removeIf(l -> l.player.equals(player));
        LINES.add(new Line(player, c == null ? player : c.label, c == null ? 0xFFFFFFFF : c.color,
                " is At " + location + "!", System.currentTimeMillis() + PotatoMod.config.titleSeconds * 1000L));
    }

    public static void clear() {
        LINES.clear();
    }

    public static void render(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        LINES.removeIf(l -> l.expires < now);
        for (int i = 0; i < LINES.size(); i++) {
            Line l = LINES.get(i);
            draw(g, i, l.who, l.whoColor, l.rest);
        }
    }

    public static void draw(GuiGraphicsExtractor g, int row, String who, int whoColor, String rest) {
        Minecraft mc = Minecraft.getInstance();
        Config c = PotatoMod.config;
        g.pose().pushMatrix();
        g.pose().translate(c.titleX * g.guiWidth(), c.titleY * g.guiHeight() + row * 11 * c.titleScale);
        g.pose().scale(c.titleScale, c.titleScale);
        int x = -(mc.font.width(who) + mc.font.width(rest)) / 2;
        g.text(mc.font, who, x, 0, whoColor, true);
        g.text(mc.font, rest, x + mc.font.width(who), 0, REST_COLOR, true);
        g.pose().popMatrix();
    }
}
