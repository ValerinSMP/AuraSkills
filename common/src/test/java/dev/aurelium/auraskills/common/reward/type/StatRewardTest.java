package dev.aurelium.auraskills.common.reward.type;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatRewardTest {
    @Test
    void statNameAvoidsDuplicateGlyphsInMenuEntries() {
        String format = "{color}+{num} {symbol} {stat_name}";
        assertEquals("<gold>+2 ⛏ Velocidad Minera",
                StatReward.formatMenuEntry(format, "<gold>", "2", "⛏", "⛏ Velocidad Minera"));
        assertEquals("<gold>+2 ⛏ Velocidad Minera",
                StatReward.formatMenuEntry(format, "<gold>", "2", "⛏", "Velocidad Minera"));
        assertEquals("⛏ Velocidad Minera",
                StatReward.formatMenuEntry("{stat}", "<gold>", "2", "⛏", "⛏ Velocidad Minera"));
    }
}
