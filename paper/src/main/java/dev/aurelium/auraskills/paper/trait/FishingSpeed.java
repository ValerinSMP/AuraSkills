package dev.aurelium.auraskills.paper.trait;

final class FishingSpeed {
    private FishingSpeed() {}

    static int approachTicks(int ticks, double speed) {
        double reduction = Math.clamp(speed, 0, 50) / 100;
        return Math.max(1, (int) Math.round(ticks * (1 - reduction)));
    }
}
