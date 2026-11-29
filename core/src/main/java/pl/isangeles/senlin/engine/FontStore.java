/*
 * FontStore.java
 *
 * Global font store, replaces GBase fonts map.
 * Generates libGDX BitmapFonts from TTF files through gdx-freetype,
 * with a charset collected from all game text files so that any
 * language (including CJK) renders correctly.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import pl.isangeles.senlin.util.Fs;

/**
 * Cache of generated {@link BitmapFont}s. Fonts are identified by TTF file
 * and size; glyph charset is gathered from game text files at first use.
 */
public final class FontStore {
  private static final Map<String, BitmapFont> fonts = new HashMap<>();
  private static String charset;
  private static final int MAX_GLYPHS = 4000;

  private FontStore() {}

  /**
   * Returns (and lazily generates) bitmap font for specified TTF font.
   *
   * @param font Game font descriptor
   * @return libGDX bitmap font
   */
  public static BitmapFont getBitmapFont(GameFont font) {
    String key = font.getFontFile().getAbsolutePath() + "@" + Math.round(font.getSizeF());
    BitmapFont cached = fonts.get(key);
    if (cached != null) {
      return cached;
    }
    FileHandle handle = Gdx.files.absolute(font.getFontFile().getAbsolutePath());
    FreeTypeFontGenerator generator = new FreeTypeFontGenerator(handle);
    FreeTypeFontParameter parameter = new FreeTypeFontParameter();
    parameter.size = Math.max(6, Math.round(font.getSizeF()));
    // Renderer uses a y-down camera: glyphs must be flipped to stay upright
    parameter.flip = true;
    parameter.characters = getCharset();
    parameter.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    parameter.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    BitmapFont bitmapFont = generator.generateFont(parameter);
    generator.dispose();
    fonts.put(key, bitmapFont);
    return bitmapFont;
  }

  /** Disposes all generated fonts, called on application shutdown. */
  public static void dispose() {
    for (BitmapFont font : fonts.values()) {
      font.dispose();
    }
    fonts.clear();
  }

  /**
   * Builds glyph charset from default latin set plus every non-ASCII character
   * found in game text files (lang folders, module texts).
   *
   * @return Charset string for FreeType generation
   */
  private static String getCharset() {
    if (charset != null) {
      return charset;
    }
    StringBuilder sb = new StringBuilder(FreeTypeFontGenerator.DEFAULT_CHARS);
    try {
      Path langDir = Fs.data("lang").toPath();
      Path modulesDir = Fs.data("modules").toPath();
      collectChars(langDir, sb);
      collectChars(modulesDir, sb);
    } catch (IOException | NullPointerException e) {
      Gdx.app.error("FontStore", "Unable to collect charset, using defaults", e);
    }
    // cap the amount of generated glyphs
    if (sb.length() > MAX_GLYPHS) {
      sb.setLength(MAX_GLYPHS);
    }
    charset = sb.toString();
    return charset;
  }

  /**
   * Appends all non-ASCII characters from text-like files under given path.
   *
   * @param dir Directory to scan
   * @param sb Builder to append characters to
   * @throws IOException On read errors
   */
  private static void collectChars(Path dir, StringBuilder sb) throws IOException {
    if (!Files.isDirectory(dir)) {
      return;
    }
    try (Stream<Path> files = Files.walk(dir)) {
      files
          .filter(Files::isRegularFile)
          .filter(
              p -> {
                String lower = p.toString().toLowerCase();
                // .lang included: language packs (e.g. chinese menu/ui texts) are
                // the primary source of CJK glyphs for font generation
                return lower.endsWith(".txt")
                    || lower.endsWith(".xml")
                    || lower.endsWith(".csv")
                    || lower.endsWith(".lang");
              })
          .forEach(
              p -> {
                try {
                  String content = Files.readString(p, StandardCharsets.UTF_8);
                  for (int i = 0; i < content.length(); i++) {
                    char c = content.charAt(i);
                    if (c >= 32 && sb.indexOf(String.valueOf(c)) < 0) {
                      sb.append(c);
                    }
                  }
                } catch (IOException e) {
                  // skip unreadable file
                }
              });
    }
  }
}
