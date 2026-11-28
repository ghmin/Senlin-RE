/*
 * Color.java
 *
 * Color backed by com.badlogic.gdx.graphics.Color with Slick2D-compatible
 * constructors (8-bit int components like the original game code).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Game color with Slick-style int constructors, backed by libGDX Color. */
public class Color extends com.badlogic.gdx.graphics.Color {
  private static final long serialVersionUID = 1L;

  /** White color constant. */
  public static final Color WHITE = new Color(1f, 1f, 1f, 1f);
  /** Red color constant. */
  public static final Color RED = new Color(1f, 0f, 0f, 1f);
  /** Black color constant. */
  public static final Color BLACK = new Color(0f, 0f, 0f, 1f);
  /** White color constant (lowercase, Slick2D compatibility). */
  public static final Color white = WHITE;
  /** Red color constant (lowercase, Slick2D compatibility). */
  public static final Color red = RED;
  /** Black color constant (lowercase, Slick2D compatibility). */
  public static final Color black = BLACK;

  /** Slick-style constructor with 8-bit int components. */
  public Color(int r, int g, int b) {
    super(r / 255f, g / 255f, b / 255f, 1f);
  }

  /** Slick-style constructor with 8-bit int components and alpha. */
  public Color(int r, int g, int b, int a) {
    super(r / 255f, g / 255f, b / 255f, a / 255f);
  }

  /** libGDX-style constructor with float components (0.0-1.0). */
  public Color(float r, float g, float b, float a) {
    super(r, g, b, a);
  }

  /** Copy constructor. */
  public Color(com.badlogic.gdx.graphics.Color other) {
    super(other.r, other.g, other.b, other.a);
  }
}
