/*
 * DesktopLauncher.java
 *
 * Desktop (LWJGL3) launcher for Senlin.
 * Replaces the Slick2D AppGameContainer bootstrap from SenlinGame.main().
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.lwjgl3;

import com.badlogic.gdx.Graphics.DisplayMode;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import pl.isangeles.senlin.SenlinGame;
import pl.isangeles.senlin.util.Settings;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Desktop entry point (libGDX LWJGL3 backend). */
public class DesktopLauncher {
  /** Default design width if game.conf is unavailable. */
  private static final int DEFAULT_WIDTH = 1600;
  /** Default design height if game.conf is unavailable. */
  private static final int DEFAULT_HEIGHT = 900;

  /**
   * Launches the game.
   *
   * @param args Unused
   */
  public static void main(String[] args) {
    System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    int[] res;
    try {
      res = Settings.getResolution();
    } catch (RuntimeException e) {
      res = new int[] {DEFAULT_WIDTH, DEFAULT_HEIGHT};
    }

    Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
    config.setTitle("Senlin");
    config.setForegroundFPS(60);
    config.useVsync(true);
    config.setWindowIcon("icon.png");
    if (Settings.isFullscreen()) {
      DisplayMode displayMode = Lwjgl3ApplicationConfiguration.getDisplayMode();
      config.setFullscreenMode(displayMode);
    } else {
      config.setWindowedMode(res[0], res[1]);
    }
    new Lwjgl3Application(new SenlinGame("Senlin " + SenlinGame.VERSION), config);
  }
}
