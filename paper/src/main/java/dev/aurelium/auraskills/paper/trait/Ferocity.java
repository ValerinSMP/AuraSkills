package dev.aurelium.auraskills.paper.trait;

final class Ferocity {
    private Ferocity() {}

    static int extraHits(double value, double roll) {
        double capped = Math.clamp(value, 0.0, 500.0);
        return (int) (capped / 100.0) + (roll < capped % 100.0 / 100.0 ? 1 : 0);
    }
}
