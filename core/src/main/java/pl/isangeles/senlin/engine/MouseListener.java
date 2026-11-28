/*
 * MouseListener.java
 *
 * Mouse listener interface, signature-compatible with
 * org.newdawn.slick.MouseListener (incl. the ControlledInputReceiver
 * methods implemented by the GUI classes). Events are dispatched by
 * GameInput, which acts as the single libGDX InputProcessor.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Mouse listener with Slick2D event signatures. */
public interface MouseListener {
  /**
   * Called on mouse wheel movement.
   *
   * @param change Wheel change (positive/negative)
   */
  void mouseWheelMoved(int change);

  /**
   * Called on mouse click (press + release).
   *
   * @param button Button index
   * @param x Mouse position on x axis
   * @param y Mouse position on y axis
   * @param clickCount Click count (double-click = 2)
   */
  void mouseClicked(int button, int x, int y, int clickCount);

  /**
   * Called on mouse button press.
   *
   * @param button Button index
   * @param x Mouse position on x axis
   * @param y Mouse position on y axis
   */
  void mousePressed(int button, int x, int y);

  /**
   * Called on mouse button release.
   *
   * @param button Button index
   * @param x Mouse position on x axis
   * @param y Mouse position on y axis
   */
  void mouseReleased(int button, int x, int y);

  /**
   * Called on mouse drag.
   *
   * @param oldx Previous position on x axis
   * @param oldy Previous position on y axis
   * @param newx New position on x axis
   * @param newy New position on y axis
   */
  void mouseDragged(int oldx, int oldy, int newx, int newy);

  /**
   * Called on mouse move.
   *
   * @param oldx Previous position on x axis
   * @param oldy Previous position on y axis
   * @param newx New position on x axis
   * @param newy New position on y axis
   */
  void mouseMoved(int oldx, int oldy, int newx, int newy);

  /** Called when input for this listener starts. */
  void inputStarted();

  /** Called when input for this listener ends. */
  void inputEnded();

  /**
   * Returns true if this listener accepts input.
   *
   * @return True if listener is active
   */
  boolean isAcceptingInput();

  /**
   * Sets input source for this listener (compatibility method).
   *
   * @param input Engine input
   */
  void setInput(GameInput input);
}
