package com.potatomod;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public final class PotatoMod implements ClientModInitializer {
    public static Config config;
    private boolean openGui;
    private int ticks;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Minecraft mc = Minecraft.getInstance();
            Callouts.Callout call = Callouts.parse(message.getString());
            if (call == null || mc.player == null) return;
            if (!config.showOwnCallouts && call.player().equals(mc.player.getName().getString())) return;
            Classes.update(mc);
            Titles.add(call.player(), call.location());
            PovCamera.onCallout(call.player(), call.location());
            if (config.sound) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.5f);
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (openGui) {
                openGui = false;
                mc.setScreenAndShow(new GuiScreen());
            }
            if (++ticks % 20 == 0) Classes.update(mc);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            Classes.clear();
            Titles.clear();
            PovCamera.reset();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("potatomod", "hud"), (g, tracker) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.gui.screen() instanceof GuiScreen) return;
            Titles.render(g);
            PovCamera.render(g, tracker.getGameTimeDeltaPartialTick(false), false);
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(Boxes::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                literal("potatomod")
                        .then(literal("gui").executes(ctx -> {
                            openGui = true; // opened next tick, after chat has closed
                            return 1;
                        }))
                        .then(literal("test").executes(ctx -> {
                            String me = Minecraft.getInstance().player.getName().getString();
                            Titles.add(me, "Core");
                            PovCamera.onCallout(me, "Core");
                            return 1;
                        }))
                        .then(literal("pov")
                                .then(literal("auto").executes(ctx -> {
                                    PovCamera.locked = null;
                                    return 1;
                                }))
                                .then(RequiredArgumentBuilder
                                        .<FabricClientCommandSource, String>argument("player", StringArgumentType.word())
                                        .executes(ctx -> {
                                            PovCamera.locked = StringArgumentType.getString(ctx, "player");
                                            return 1;
                                        })))));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }
}
