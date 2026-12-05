package com.klob.echo.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UiTest {
  @Test
  public void headingCaseCapitalizesEveryWordExceptAppName() {
    assertEquals("Saving Clips", Ui.headingCase("Saving clips", "echo"));
    assertEquals(
        "Rolling History And Quality", Ui.headingCase("Rolling history and quality", "echo"));
    assertEquals("About echo", Ui.headingCase("About echo", "echo"));
    assertEquals("Spoken Camera Commands", Ui.headingCase("Spoken camera commands", "echo"));
    assertEquals("Open-Source Licenses", Ui.headingCase("Open-source licenses", "echo"));
    assertEquals("GPS And HTTPS", Ui.headingCase("GPS and HTTPS", "echo"));
  }
}
