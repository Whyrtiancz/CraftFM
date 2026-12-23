package fr.gueffier.craftfm.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VolumeControlTest {

    @Test
    void changesByWholePercents() {
        assertEquals(0.85, VolumeControl.step(0.8, 5));
        assertEquals(0.75, VolumeControl.step(0.8, -5));
    }

    @Test
    void staysBetweenZeroAndFull() {
        assertEquals(1.0, VolumeControl.step(0.98, 5));
        assertEquals(0.0, VolumeControl.step(0.02, -5));
    }

    @Test
    void doesNotDrift() {
        double volume = 1.0;
        for (int i = 0; i < 20; i++) volume = VolumeControl.step(volume, -5);
        assertEquals(0.0, volume);
        for (int i = 0; i < 16; i++) volume = VolumeControl.step(volume, 5);
        assertEquals(0.8, volume);
    }
}
