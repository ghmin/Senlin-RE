/*
 * Global.java
 *
 * Copyright 2017 Dariusz Sikora <dev@isangeles.pl>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301, USA.
 *
 *
 */
package pl.isangeles.senlin.states;

import pl.isangeles.senlin.core.Chapter;
import pl.isangeles.senlin.core.character.Character;
import pl.isangeles.senlin.gui.GameCursor;
import pl.isangeles.senlin.util.Position;
import pl.isangeles.senlin.util.Settings;
import pl.isangeles.senlin.util.Size;

/**
 * Class for game globals, like player character, active chapter, etc.
 *
 * @author Isangeles
 */
public class Global {
  private static Character player;
  private static float[] cameraPos = {0, 0};
  // current UI camera zoom; needed for every screen<->world conversion:
  // the world transform is screen = (world - camPos) * zoom, so the inverse
  // is world = camPos + screen / zoom. The original Slick code ignored zoom
  // here (worked only at zoom = 1.0) - at other zooms both the destination
  // marker and the player movement target landed far away from the cursor
  // (the "click point is inaccurate" bug).
  private static float cameraZoom = 1.0f;
  private static Chapter activeChapter;

  private Global() {}
  /**
   * Sets character as player's character
   *
   * @param character Game character
   */
  public static void setPlayer(Character character) {
    player = character;
  }
  /**
   * Sets specified chapter as global active chapter
   *
   * @param chapter Game chapter
   */
  public static void setChapter(Chapter chapter) {
    activeChapter = chapter;
  }
  /**
   * Returns current player's character
   *
   * @return Player's character
   */
  public static Character getPlayer() {
    return player;
  }

  public static Chapter getChapter() {
    return activeChapter;
  }

  public static void setCamerPos(float x, float y) {
    Global.cameraPos[0] = x;
    Global.cameraPos[1] = y;
  }

  /** Stores current camera zoom for the screen/world conversions below. */
  public static void setCameraZoom(float zoom) {
    if (zoom > 0f) cameraZoom = zoom;
  }

  /** Returns current camera zoom. */
  public static float getCameraZoom() {
    return cameraZoom;
  }

  public static float[] getCameraPos() {
    return cameraPos;
  }

  public static Size getCameraSize() {
    return new Size(
        cameraPos[0] + Settings.getResolution()[0], cameraPos[1] + Settings.getResolution()[1]);
  }

  public static Position getCameraStartPos() {
    return new Position(cameraPos[0], cameraPos[1]);
  }

  public static Position getCameraEndPos() {
    // zoom-aware visible-world rect: at zoom < 1 the camera sees MORE world
    // than one design-resolution worth (res/zoom), used by the light fog of war
    return new Position(
        cameraPos[0] + Settings.getResolution()[0] / cameraZoom,
        cameraPos[1] + Settings.getResolution()[1] / cameraZoom);
  }
  /**
   * Converts raw x position to in game x position
   *
   * @param x Position on x-axis
   * @return World position on x-axis
   */
  public static float worldX(float x) {
    return ((x / cameraZoom) + cameraPos[0]) - GameCursor.WIDTH;
  }
  /**
   * Converts raw y position to in game y position
   *
   * @param y Position on y-axis
   * @return World position on y-axis
   */
  public static float worldY(float y) {
    return ((y / cameraZoom) + cameraPos[1]) - GameCursor.HEIGHT;
  }
  /**
   * Converts world x position to ui x position
   *
   * @param x Position on x-axis
   * @return Ui position on x-axis
   */
  public static float uiX(float x) {
    return x - cameraPos[0];
  }
  /**
   * Converts world y position to ui y position
   *
   * @param y Position on y-axis
   * @return Ui position on y-axis
   */
  public static float uiY(float y) {
    return y - cameraPos[1];
  }
}
