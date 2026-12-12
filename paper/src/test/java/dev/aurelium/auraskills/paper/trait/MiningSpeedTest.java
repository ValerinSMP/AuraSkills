package dev.aurelium.auraskills.paper.trait;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MiningSpeedTest {
    @Test void convertsPointsToNativeMultiplier() {
        assertEquals(0.0, MiningSpeed.nativeMultiplier(-5));
        assertEquals(0.4, MiningSpeed.nativeMultiplier(40));
        assertEquals(1.0, MiningSpeed.nativeMultiplier(100));
    }
}
