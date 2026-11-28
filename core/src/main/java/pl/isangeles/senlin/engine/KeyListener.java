/*
 * KeyListener.java
 *
 * Key listener interface, signature-compatible with
 * org.newdawn.slick.KeyListener. Events are dispatched by GameInput.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Keyboard listener with Slick2D event signatures. */
public interface KeyListener {
  /**
   * Called on key press.
   *
   * @param key Key code (see Keys)
   * @param c Typed character (may be 0)
   */
  void keyPressed(int key, char c);

  /**
   * Called on key release.
   *
   * @param key Key code (see Keys)
   * @param c Typed character (may be 0)
   */
  void keyReleased(int key, char c);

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
