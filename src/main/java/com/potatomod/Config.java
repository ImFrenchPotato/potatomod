package com.potatomod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    // Positions are fractions of the screen (x = centre of the element, y = its top).
    public float titleX = 0.5f, titleY = 0.15f, titleScale = 2.5f;
    public float povX = 0.82f, povY = 0.05f, povScale = 1.0f;
    public boolean povEnabled = true;
    public int povFps = 20;
    public int povResolution = 0;      // index into PovCamera.SIZES
    public int titleSeconds = 8;
    public int povSeconds = 20;        // how long the window follows the latest caller
    public boolean showOwnCallouts = false;
    public boolean sound = true;
    public boolean grid = false;
    public int gridSize = 20;
    public boolean terminalBoxes = true, leverBoxes = true;
    public int terminalOutward = 1;    // blocks out from the terminal's wall

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("potatomod.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            System.err.println("[PotatoMod] Bad config, using defaults: " + e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[PotatoMod] Could not save config: " + e);
        }
    }
}
