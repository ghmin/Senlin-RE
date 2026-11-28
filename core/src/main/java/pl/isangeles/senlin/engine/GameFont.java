/*
 * GameFont.java
 *
 * Font descriptor replacing java.awt.Font in game code.
 * Only the small subset of the AWT API used by the game is provided
 * (createFont/deriveFont/getSize). Actual rendering is done by TextFont
 * which generates libGDX BitmapFonts via gdx-freetype.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import java.io.File;
import java.io.IOException;

/**
 * Font descriptor backed by a TTF file. Rendering into a BitmapFont is done
 * lazily by {@link TextFont} through the gdx-freetype extension.
 */
public class GameFont {
  /** Font format constant, mirrors java.awt.Font.TRUETYPE_FONT. */
  public static final int TRUETYPE_FONT = 1;

  private final File fontFile;
  private final float size;

  private GameFont(File fontFile, float size) {
    this.fontFile = fontFile;
    this.size = size;
  }

  /**
   * Creates font from TTF file, mirrors java.awt.Font.createFont(...).
   *
   * @param format Must be GameFont.TRUETYPE_FONT
   * @param fontFile TTF file
   * @return New game font with default size
   * @throws java.awt.FontFormatException If file is not a valid TTF font
   * @throws IOException If font file cannot be read
   */
  public static GameFont createFont(int format, File fontFile)
      throws java.awt.FontFormatException, IOException {
    if (format != TRUETYPE_FONT) {
      throw new java.awt.FontFormatException("Only TRUETYPE_FONT is supported");
    }
    return new GameFont(fontFile, 12f);
  }

  /**
   * Returns font derived with new size, mirrors java.awt.Font.deriveFont(float).
   *
   * @param size New font size
   * @return Derived font
   */
  public GameFont deriveFont(float size) {
    return new GameFont(fontFile, size);
  }

  /**
   * Returns font size.
   *
   * @return Font size
   */
  public int getSize() {
    return Math.round(size);
  }

  /**
   * Returns raw font size (before rounding).
   *
   * @return Font size as float
   */
  public float getSizeF() {
    return size;
  }

  /**
   * Returns path to underlying TTF file.
   *
   * @return Font file
   */
  public File getFontFile() {
    return fontFile;
  }
}
