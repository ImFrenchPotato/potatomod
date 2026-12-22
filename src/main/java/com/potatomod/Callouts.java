package com.potatomod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a party chat line into a callout. No Minecraft imports, so it can be tested on its own. */
public final class Callouts {
    public record Callout(String player, String location) {}

    private static final Pattern PARTY =
            Pattern.compile("^Party > (?:\\[[^\\]]+\\] )*(\\w{1,16})(?: [^:]*)?: (.+)$");

    // {what people type (regex), what the title says}. Add your own spots here. Longer names go first.
    private static final String[][] SPOTS = {
            {"split ?ee ?2", "Split EE2"},
            {"(?:pre[ -]?)?ee ?2 ?high|high ?ee ?2", "High EE2"},
            {"(?:pre[ -]?)?ee ?2", "EE2"},
            {"(?:pre[ -]?)?ee ?3", "EE3"},
            {"(?:pre[ -]?)?ee ?4", "EE4"},
            {"core", "Core"},
            {"tunnel", "Tunnel"},
            {"mid", "Mid"},
            {"ss|simon says", "SS"},
            {"i ?4", "I4"},
            {"(?:pre[ -]?)?dev(?:ice)?", "Device"},
            {"safe ?spot", "Safespot"},
    };

    public static Callout parse(String line) {
        Matcher party = PARTY.matcher(line.replaceAll("§.", "").trim());
        if (!party.matches()) return null;
        String text = party.group(2).trim();
        for (String[] spot : SPOTS) {
            // The whole message has to be a callout, so "who is ee2?" does not fire.
            String regex = "(?i)(?:(?:i'?m|i am) )?(?:(?:at|in|inside) )?(?:" + spot[0] + ")[!. ]*";
            if (text.matches(regex)) return new Callout(party.group(1), spot[1]);
        }
        return null;
    }
}
