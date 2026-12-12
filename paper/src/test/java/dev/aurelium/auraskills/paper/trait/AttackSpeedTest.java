package dev.aurelium.auraskills.paper.trait;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AttackSpeedTest {
    @Test
    void matchesHypixelInvulnerabilityTickFormulaAndCap() {
        assertEquals(10, AttackSpeed.invulnerabilityTicks(-1));
        assertEquals(10, AttackSpeed.invulnerabilityTicks(0));
        assertEquals(9, AttackSpeed.invulnerabilityTicks(6));
        assertEquals(5, AttackSpeed.invulnerabilityTicks(82));
        assertEquals(5, AttackSpeed.invulnerabilityTicks(100));
        assertEquals(5, AttackSpeed.invulnerabilityTicks(500));
    }
}
