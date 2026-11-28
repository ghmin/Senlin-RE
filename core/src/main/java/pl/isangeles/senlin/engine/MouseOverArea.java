/*
 * MouseOverArea.java
 *
 * Mouse-sensitive rectangle, replaces org.newdawn.slick.gui.MouseOverArea.
 * Keeps constructor signatures and the methods used by the game
 * (setLocation, isMouseOver).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Mouse-over sensitive area backed by rectangle hit test. */
public class MouseOverArea {
  private final GameInput input;
  private final Image image;
  private float x;
  private float y;
  private float width;
  private float height;
  private boolean mouseOver;

  /**
   * Creates area at given position with image size.
   *
   * @param container Game container
   * @param image Area image (defines area size)
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public MouseOverArea(GameContainer container, Image image, int x, int y) {
    this(container, image, x, y, image.getWidth(), image.getHeight());
  }

  /**
   * Creates area at given position with explicit size.
   *
   * @param container Game container
   * @param image Area image
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Area width
   * @param height Area height
   */
  public MouseOverArea(GameContainer container, Image image, int x, int y, int width, int height) {
    this.input = container.getInput();
    this.image = image;
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
  }

  /**
   * Returns true if mouse cursor is over the area.
   *
   * @return True if mouse over area
   */
  public boolean isMouseOver() {
    int mx = input.getMouseX();
    int my = input.getMouseY();
    mouseOver = mx >= x && mx <= x + width && my >= y && my <= y + height;
    return mouseOver;
  }

  /**
   * Moves area to given position.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public void setLocation(float x, float y) {
    this.x = x;
    this.y = y;
  }

  /**
   * Sets area size.
   *
   * @param width Area width
   * @param height Area height
   */
  public void setSize(float width, float height) {
    this.width = width;
    this.height = height;
  }

  /**
   * Returns area image.
   *
   * @return Area image
   */
  public Image getImage() {
    return image;
  }

  /**
   * Returns current mouse-over state (from last isMouseOver call).
   *
   * @return True if mouse was over area
   */
  public boolean isMouseOverState() {
    return mouseOver;
  }
}
