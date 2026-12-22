package com.potatomod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A simplified first-person view of a teammate: one ray per pixel through the blocks your client
 * has loaded, coloured with map colours. It has no textures.
 */
public final class PovCamera {
    public static final int[][] SIZES = {{64, 36}, {96, 54}, {128, 72}};
    public static final int WIDTH = 160, HEIGHT = 90;
    private static final int SKY = 0xFF101018;

    public static String locked;          // set with /potatomod pov <name>
    private static String caller, spot = "";
    private static long callerUntil, lastFrame;
    private static int[] pixels = new int[0];
    private static int cols, rows;
    private static String shown;

    public static void onCallout(String player, String location) {
        if (locked != null && !locked.equalsIgnoreCase(player)) return;
        caller = player;
        spot = location;
        callerUntil = System.currentTimeMillis() + PotatoMod.config.povSeconds * 1000L;
        lastFrame = 0;
    }

    public static void reset() {
        caller = null;
        locked = null;
        spot = "";
        shown = null;
    }

    private static String target() {
        if (locked != null) return locked;
        return System.currentTimeMillis() < callerUntil ? caller : null;
    }

    public static void render(GuiGraphicsExtractor g, float partialTick, boolean preview) {
        Config c = PotatoMod.config;
        Minecraft mc = Minecraft.getInstance();
        String name = target();
        if (!c.povEnabled || (name == null && !preview)) return;

        Player player = null;
        if (name != null) {
            for (Player p : mc.level.players()) {
                if (p.getName().getString().equalsIgnoreCase(name)) player = p;
            }
        }

        g.pose().pushMatrix();
        g.pose().translate(c.povX * g.guiWidth() - WIDTH * c.povScale / 2f, c.povY * g.guiHeight());
        g.pose().scale(c.povScale, c.povScale);
        g.fill(-1, -1, WIDTH + 1, HEIGHT + 1, 0xFF000000);

        if (player == null) {
            g.fill(0, 0, WIDTH, HEIGHT, SKY);
            String msg = name == null ? "POV preview" : name + " is out of range";
            g.text(mc.font, msg, (WIDTH - mc.font.width(msg)) / 2, HEIGHT / 2 - 4, 0xFFFFFFFF, true);
        } else {
            long now = System.nanoTime();
            if (!name.equals(shown) || now - lastFrame >= 1_000_000_000L / c.povFps) {
                trace(mc, player, partialTick);
                lastFrame = now;
                shown = name;
            }
            draw(g);
            // their crosshair
            g.fill(WIDTH / 2 - 3, HEIGHT / 2, WIDTH / 2 + 4, HEIGHT / 2 + 1, 0xFFFFFFFF);
            g.fill(WIDTH / 2, HEIGHT / 2 - 3, WIDTH / 2 + 1, HEIGHT / 2 + 4, 0xFFFFFFFF);
            String where = name.equalsIgnoreCase(caller) ? " " + spot : "";
            g.text(mc.font, name + where, 2, 2, 0xFFFFFFFF, true);
            g.text(mc.font, String.format("%.0f %.0f %.0f", player.getX(), player.getY(), player.getZ()),
                    2, HEIGHT - 10, 0xFFFFFFFF, true);
        }
        g.pose().popMatrix();
    }

    private static void trace(Minecraft mc, Player player, float partialTick) {
        int[] size = SIZES[Math.floorMod(PotatoMod.config.povResolution, SIZES.length)];
        cols = size[0];
        rows = size[1];
        if (pixels.length != cols * rows) pixels = new int[cols * rows];

        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 forward = player.getViewVector(partialTick);
        double yaw = Math.toRadians(player.getViewYRot(partialTick));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double tan = Math.tan(Math.toRadians(35)); // 70 degree vertical FOV
        double aspect = (double) cols / rows;
        double range = Math.min(mc.options.getEffectiveRenderDistance() * 16, 64);

        for (int y = 0; y < rows; y++) {
            double v = (1 - 2 * (y + 0.5) / rows) * tan;
            for (int x = 0; x < cols; x++) {
                double u = (2 * (x + 0.5) / cols - 1) * tan * aspect;
                Vec3 dir = forward.add(right.scale(u)).add(up.scale(v)).normalize();
                BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(dir.scale(range)),
                        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                pixels[y * cols + x] = hit.getType() == HitResult.Type.MISS ? SKY : shade(mc, hit, eye, range);
            }
        }
    }

    private static int shade(Minecraft mc, BlockHitResult hit, Vec3 eye, double range) {
        BlockPos pos = hit.getBlockPos();
        int rgb = mc.level.getBlockState(pos).getMapColor(mc.level, pos).col;
        if (rgb == 0) rgb = 0xB0B0B0;
        double light = switch (hit.getDirection()) {
            case UP -> 1.0;
            case DOWN -> 0.5;
            case NORTH, SOUTH -> 0.8;
            default -> 0.65;
        };
        // checker pattern and distance fade so single blocks can be told apart
        if (((pos.getX() + pos.getY() + pos.getZ()) & 1) == 0) light *= 0.9;
        light *= 1 - 0.5 * Math.min(1, hit.getLocation().distanceTo(eye) / range);
        int r = (int) (((rgb >> 16) & 255) * light);
        int gr = (int) (((rgb >> 8) & 255) * light);
        int b = (int) ((rgb & 255) * light);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    private static void draw(GuiGraphicsExtractor g) {
        g.pose().pushMatrix();
        g.pose().scale((float) WIDTH / cols, (float) HEIGHT / rows);
        for (int y = 0; y < rows; y++) {
            int start = 0;
            for (int x = 1; x <= cols; x++) {
                // join runs of the same colour into one rectangle
                if (x == cols || pixels[y * cols + x] != pixels[y * cols + start]) {
                    g.fill(start, y, x, y + 1, pixels[y * cols + start]);
                    start = x;
                }
            }
        }
        g.pose().popMatrix();
    }
}
