package dev.aurelium.auraskills.paper.trait;

final class MiningSpeed {
    private MiningSpeed() {}

    static double nativeMultiplier(double miningSpeed) {
        return Math.max(0, miningSpeed) / 100.0;
    }
}
