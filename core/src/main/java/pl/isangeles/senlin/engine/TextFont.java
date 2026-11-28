/*
 * TextFont.java
 *
 * TrueType text renderer backed by libGDX BitmapFont (gdx-freetype).
 * Replaces org.newdawn.slick.TrueTypeFont; drawString(x, y, ...) keeps
 * the Slick2D convention: y is the TOP edge of the text line.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;

/** Text renderer on top of libGDX BitmapFont, Slick drawString semantics. */
public class TextFont {
  private final BitmapFont bitmapFont;
  private final float capHeight;

  /**
   * Creates text font from given game font.
   *
   * @param font Game font descriptor (TTF + size)
   * @param antialias Kept for API compatibility, smoothing is always enabled
   */
  public TextFont(GameFont font, boolean antialias) {
    this.bitmapFont = FontStore.getBitmapFont(font);
    this.capHeight = bitmapFont.getCapHeight();
  }

  /**
   * Draws text with top-left position.
   *
   * @param x Position on x axis
   * @param y Position of text top edge
   * @param text Text to draw
   */
  public void drawString(float x, float y, String text) {
    drawString(x, y, text, null);
  }

  /**
   * Draws text with top-left position and given color.
   *
   * @param x Position on x axis
   * @param y Position of text top edge
   * @param text Text to draw
   * @param color Text color (null = white)
   */
  public void drawString(float x, float y, String text, Color color) {
    if (text == null || text.isEmpty()) {
      return;
    }
    com.badlogic.gdx.graphics.Color oldColor = bitmapFont.getColor();
    if (color != null) {
      bitmapFont.setColor(color.r, color.g, color.b, color.a);
    } else {
      bitmapFont.setColor(1f, 1f, 1f, 1f);
    }
    Painter.active().drawText(bitmapFont, text, x, y + capHeight);
    bitmapFont.setColor(oldColor);
  }

  /**
   * Returns width of given text in pixels.
   *
   * @param text Text to measure
   * @return Text width
   */
  public float getWidth(String text) {
    if (text == null || text.isEmpty()) {
      return 0f;
    }
    GlyphLayout layout = new GlyphLayout(bitmapFont, text);
    return layout.width;
  }

  /**
   * Returns line height of this font.
   *
   * @return Line height in pixels
   */
  public float getHeight() {
    return bitmapFont.getLineHeight();
  }

  /**
   * Returns height of given text (line height, Slick TrueTypeFont.getHeight(String) mirror).
   *
   * @param text Text to measure (kept for API compatibility)
   * @return Text height
   */
  public float getHeight(String text) {
    if (text == null || text.isEmpty()) {
      return bitmapFont.getLineHeight();
    }
    GlyphLayout layout = new GlyphLayout(bitmapFont, text);
    return layout.height;
  }
}
