package dev.aurelium.auraskills.bukkit.menus.shared;

public final class StatMenuText {
    private StatMenuText() {}

    public static String untintedGlyph(String label) {
        if (label.length() < 2 || label.charAt(1) != ' ') return label;
        char glyph = label.charAt(0);
        if (glyph < '\uE2C0' || glyph > '\uE2CB') return label;
        return "<white>" + glyph + "</white>" + label.substring(1);
    }
}
