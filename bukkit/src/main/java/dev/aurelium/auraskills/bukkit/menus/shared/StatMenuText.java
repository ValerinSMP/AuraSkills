package dev.aurelium.auraskills.bukkit.menus.shared;

public final class StatMenuText {
    private StatMenuText() {}

    public static String originalColors(String symbol) {
        if (symbol.length() != 1) return symbol;
        char glyph = symbol.charAt(0);
        return glyph >= '\uE2C2' && glyph <= '\uE2CE' ? "<white>" + glyph + "</white>" : symbol;
    }

    public static String untintedGlyph(String label) {
        if (label.length() < 2 || label.charAt(1) != ' ') return label;
        char glyph = label.charAt(0);
        if (glyph < '\uE2C0' || glyph > '\uE2CE') return label;
        return "<white>" + glyph + "</white>" + label.substring(1);
    }
}
