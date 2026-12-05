package com.klob.echo.ui;

import static org.junit.Assert.*;

import org.junit.Test;

public class RainbowModeTest {
  @Test
  public void sevenTapsWithinThreeSecondsTriggersAndResets() {
    RainbowMode.TapSequence taps = new RainbowMode.TapSequence();
    for (int i = 0; i < 6; i++) {
      assertFalse(taps.record(1000L + i * 400L));
    }
    assertTrue(taps.record(1000L + 6 * 400L));
    assertFalse(taps.record(1000L + 7 * 400L));
  }

  @Test
  public void slowTapsDoNotTriggerUntilSevenFallInWindow() {
    RainbowMode.TapSequence taps = new RainbowMode.TapSequence();
    assertFalse(taps.record(0L));
    for (int i = 1; i <= 5; i++) {
      assertFalse(taps.record(2000L + i * 300L));
    }
    assertFalse(taps.record(3501L));
    assertTrue(taps.record(3800L));
  }

  @Test
  public void konamiSequenceMatchesIncludingLeadingOverlap() {
    RainbowMode.KonamiSequence konami = new RainbowMode.KonamiSequence();
    int[] withExtraUp = {
      RainbowMode.KonamiSequence.UP,
      RainbowMode.KonamiSequence.UP,
      RainbowMode.KonamiSequence.UP,
      RainbowMode.KonamiSequence.DOWN,
      RainbowMode.KonamiSequence.DOWN,
      RainbowMode.KonamiSequence.LEFT,
      RainbowMode.KonamiSequence.RIGHT,
      RainbowMode.KonamiSequence.LEFT,
      RainbowMode.KonamiSequence.RIGHT,
      RainbowMode.KonamiSequence.B,
    };
    for (int token : withExtraUp) {
      assertFalse(konami.record(token));
    }
    assertTrue(konami.record(RainbowMode.KonamiSequence.A));
    assertFalse(konami.record(RainbowMode.KonamiSequence.A));
  }

  @Test
  public void wrongKeyResetsKonamiSequence() {
    RainbowMode.KonamiSequence konami = new RainbowMode.KonamiSequence();
    assertFalse(konami.record(RainbowMode.KonamiSequence.UP));
    assertFalse(konami.record(RainbowMode.KonamiSequence.UP));
    assertFalse(konami.record(0));
    assertFalse(konami.record(RainbowMode.KonamiSequence.DOWN));
    assertFalse(konami.record(RainbowMode.KonamiSequence.DOWN));
  }
}
