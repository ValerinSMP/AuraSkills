package dev.aurelium.auraskills.paper.trait;

final class AttackSpeed {
    private AttackSpeed() {}

    static int invulnerabilityTicks(double value) {
        double capped = Math.clamp(value, 0.0, 100.0);
        return (int) Math.round(10.0 / (1.0 + capped / 100.0));
    }
}
