package com.potatomod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Red boxes on inactive terminals and levers. Recomputed each frame, so finished ones vanish. */
public final class Boxes {
    private static final int RED = 0xFFFF2020;

    public static void render(LevelRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        Config c = PotatoMod.config;
        if (mc.level == null) return;

        List<AABB> boxes = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand stand)) continue;
            String name = stand.getName().getString().replaceAll("§.", "");
            if (c.terminalBoxes && name.equals("Inactive Terminal")) boxes.add(new AABB(terminal(mc, stand)));
            if (c.leverBoxes && name.equals("Not Activated")) boxes.add(lever(mc, stand));
        }
        if (boxes.isEmpty()) return;

        Vec3 cam = mc.gameRenderer.mainCamera().position();
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.LINES, (pose, buffer) -> {
            for (AABB box : boxes) outline(pose, buffer, box.move(-cam.x, -cam.y, -cam.z));
        });
    }

    private static BlockPos terminal(Minecraft mc, ArmorStand stand) {
        BlockPos cell = BlockPos.containing(stand.getX(), stand.getY() + 1.2, stand.getZ());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos wall = cell.relative(d);
            if (mc.level.getBlockState(wall).isSolidRender()) {
                return wall.relative(d.getOpposite(), PotatoMod.config.terminalOutward);
            }
        }
        return cell;
    }

    private static AABB lever(Minecraft mc, ArmorStand stand) {
        BlockPos base = stand.blockPosition();
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 3, 1))) {
            if (mc.level.getBlockState(p).is(Blocks.LEVER)
                    && (best == null || p.distSqr(base.above(2)) < best.distSqr(base.above(2)))) {
                best = p.immutable();
            }
        }
        if (best != null) return new AABB(best);
        Vec3 s = stand.position();
        return new AABB(s.x - 0.5, s.y + 2, s.z - 0.5, s.x + 0.5, s.y + 3, s.z + 0.5);
    }

    private static void outline(PoseStack.Pose pose, VertexConsumer buffer, AABB b) {
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
        float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
        for (float y : new float[]{y0, y1}) {
            line(pose, buffer, x0, y, z0, x1, y, z0);
            line(pose, buffer, x1, y, z0, x1, y, z1);
            line(pose, buffer, x1, y, z1, x0, y, z1);
            line(pose, buffer, x0, y, z1, x0, y, z0);
        }
        line(pose, buffer, x0, y0, z0, x0, y1, z0);
        line(pose, buffer, x1, y0, z0, x1, y1, z0);
        line(pose, buffer, x1, y0, z1, x1, y1, z1);
        line(pose, buffer, x0, y0, z1, x0, y1, z1);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer,
                             float x0, float y0, float z0, float x1, float y1, float z1) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        buffer.addVertex(pose, x0, y0, z0).setColor(RED).setNormal(pose, dx, dy, dz).setLineWidth(3f);
        buffer.addVertex(pose, x1, y1, z1).setColor(RED).setNormal(pose, dx, dy, dz).setLineWidth(3f);
    }
}
