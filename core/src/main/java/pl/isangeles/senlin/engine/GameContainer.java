/*
 * GameContainer.java
 *
 * Game context token passed through init/render/update, replacing
 * org.newdawn.slick.GameContainer. Backed by the engine subsystems
 * (Painter, GameInput) and libGDX application lifecycle.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;

/** Game context, Slick GameContainer API surface used by the game. */
public class GameContainer {
  private final GameInput input;
  private final Painter painter;

  /**
   * Creates container.
   *
   * @param input Input hub
   * @param painter Active painter
   */
  public GameContainer(GameInput input, Painter painter) {
    this.input = input;
    this.painter = painter;
  }

  /**
   * Returns input hub.
   *
   * @return Engine input
   */
  public GameInput getInput() {
    return input;
  }

  /**
   * Returns active painter.
   *
   * @return Engine painter
   */
  public Painter getGraphics() {
    return painter;
  }

  /**
   * Returns design resolution width.
   *
   * @return Width
   */
  public int getWidth() {
    return painter.getWidth();
  }

  /**
   * Returns design resolution height.
   *
   * @return Height
   */
  public int getHeight() {
    return painter.getHeight();
  }

  /** Requests application exit. */
  public void exit() {
    Gdx.app.exit();
  }

  /**
   * Sets mouse cursor visibility.
   *
   * @param grabbed True to hide system cursor
   */
  public void setMouseGrabbed(boolean grabbed) {
    Gdx.input.setCursorCatched(grabbed);
  }

  /**
   * Sets custom mouse cursor from image.
   *
   * @param cursorImage Cursor image
   * @param hotSpotX Hotspot x
   * @param hotSpotY Hotspot y
   * @throws GameException On cursor creation failure
   */
  public void setMouseCursor(Image cursorImage, int hotSpotX, int hotSpotY) throws GameException {
    com.badlogic.gdx.graphics.TextureData data =
        cursorImage.getRegion().getTexture().getTextureData();
    if (!data.isPrepared()) {
      data.prepare();
    }
    com.badlogic.gdx.graphics.Pixmap pixmap = data.consumePixmap();
    com.badlogic.gdx.graphics.Cursor cursor = Gdx.graphics.newCursor(pixmap, hotSpotX, hotSpotY);
    Gdx.graphics.setCursor(cursor);
  }
}
