package com.potatomod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Remembers each teammate's class, read from the scoreboard sidebar with the tab list as backup. */
public final class Classes {
    public enum DungeonClass {
        HEALER("Healer", 0xFFFF55FF), MAGE("Mage", 0xFF00AAAA), BERSERK("Berserk", 0xFFFF5555),
        ARCHER("Archer", 0xFF55FF55), TANK("Tank", 0xFF5555FF);

        public final String label;
        public final int color;

        DungeonClass(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    private static final Pattern SIDEBAR = Pattern.compile("\\[([HMBAT])\\]\\s+(\\w{1,16})");
    private static final Pattern TAB =
            Pattern.compile("\\[\\d+\\] (?:\\[[^\\]]+\\] )*(\\w{1,16}) .*?\\((Healer|Mage|Berserk|Archer|Tank)\\b");
    private static final Map<String, DungeonClass> KNOWN = new HashMap<>();

    public static DungeonClass of(String player) {
        return KNOWN.get(player);
    }

    public static void clear() {
        KNOWN.clear();
    }

    public static void update(Minecraft mc) {
        if (mc.level == null || mc.getConnection() == null) return;
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            Component name = info.getTabListDisplayName();
            if (name == null) continue;
            Matcher m = TAB.matcher(name.getString().replaceAll("§.", ""));
            if (m.find()) KNOWN.put(m.group(1), DungeonClass.valueOf(m.group(2).toUpperCase()));
        }
        for (PlayerTeam team : mc.level.getScoreboard().getPlayerTeams()) {
            String line = (team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString())
                    .replaceAll("§.", "");
            Matcher m = SIDEBAR.matcher(line);
            if (!m.find()) continue;
            for (DungeonClass c : DungeonClass.values()) {
                if (c.label.startsWith(m.group(1))) {
                    // Long names get cut off on the sidebar, so only add names the tab list has not given us.
                    String seen = m.group(2);
                    if (KNOWN.keySet().stream().noneMatch(n -> n.startsWith(seen))) KNOWN.put(seen, c);
                }
            }
        }
    }
}
