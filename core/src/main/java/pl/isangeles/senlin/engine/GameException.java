/*
 * GameException.java
 *
 * Engine exception replacing org.newdawn.slick.SlickException.
 * Implemented on pure libGDX stack.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Base engine exception, replaces Slick2D SlickException. */
public class GameException extends Exception {
  private static final long serialVersionUID = 1L;

  public GameException(String message) {
    super(message);
  }

  public GameException(String message, Throwable cause) {
    super(message, cause);
  }
}
