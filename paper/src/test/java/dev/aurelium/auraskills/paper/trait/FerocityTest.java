package dev.aurelium.auraskills.paper.trait;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FerocityTest {
    @Test
    void convertsFerocityIntoGuaranteedAndChanceHits() {
        assertEquals(0, Ferocity.extraHits(-1, 0));
        assertEquals(0, Ferocity.extraHits(25, .25));
        assertEquals(1, Ferocity.extraHits(25, .24));
        assertEquals(2, Ferocity.extraHits(250, .50));
        assertEquals(3, Ferocity.extraHits(250, .49));
        assertEquals(5, Ferocity.extraHits(900, 0));
    }
}
