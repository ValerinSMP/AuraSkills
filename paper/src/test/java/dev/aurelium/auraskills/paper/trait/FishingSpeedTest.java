package dev.aurelium.auraskills.paper.trait;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FishingSpeedTest {
    @Test
    void scalesOnlyTheApproachAndCapsTheReduction() {
        assertEquals(80, FishingSpeed.approachTicks(80, 0));
        assertEquals(64, FishingSpeed.approachTicks(80, 20));
        assertEquals(40, FishingSpeed.approachTicks(80, 100));
        assertEquals(1, FishingSpeed.approachTicks(1, 50));
    }
}
