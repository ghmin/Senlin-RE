/*
 * TextureLoader.java
 *
 * Texture loading helper for the engine.
 * All engine images are loaded through this class so that every texture
 * region is created with flipped v-coordinates, matching the y-down
 * camera used by the game (Slick2D coordinate semantics).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import pl.isangeles.senlin.util.Fs;

/** Loads textures from files or streams, normalizing them for the y-down renderer. */
public final class TextureLoader {
  private TextureLoader() {}

  /**
   * Loads texture region from path inside data directory (or assets root).
   *
   * @param path Path inside assets/data or assets root
   * @return Flipped texture region
   * @throws GameException On load failure
   */
  public static TextureRegion load(String path) throws GameException {
    File file = Fs.internal(path);
    if (!file.exists()) {
      file = Fs.data(path);
    }
    if (!file.exists()) {
      throw new GameException("Texture not found: " + path);
    }
    return loadFile(file);
  }

  /**
   * Loads texture region from arbitrary file.
   *
   * @param file Image file (png/jpg/bmp)
   * @return Flipped texture region
   * @throws GameException On load failure
   */
  public static TextureRegion loadFile(File file) throws GameException {
    Texture texture = new Texture(Gdx.files.absolute(file.getAbsolutePath()));
    // Slick2D parity: NEAREST filtering. libGDX defaults to Linear, which
    // resamples every texture drawn at the resolution scale (0.8 at 1600x900)
    // and blurs the whole pixel-art game world (the "blurry screen" bug).
    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    return flip(new TextureRegion(texture));
  }

  /**
   * Loads texture region from input stream (e.g. entry of data archive).
   *
   * @param stream Image data stream
   * @param ref Reference name for error messages
   * @return Flipped texture region
   * @throws GameException On load failure
   */
  public static TextureRegion load(InputStream stream, String ref) throws GameException {
    try {
      File temp = Files.createTempFile("senlin_", ".png").toFile();
      temp.deleteOnExit();
      Files.copy(stream, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
      return loadFile(temp);
    } catch (IOException | com.badlogic.gdx.utils.GdxRuntimeException e) {
      throw new GameException("Unable to load texture: " + ref, e);
    }
  }

  /**
   * Wraps pixmap into flipped texture region (used for screenshots).
   *
   * @param pixmap Pixmap with frame buffer data
   * @return Flipped texture region
   */
  public static TextureRegion load(Pixmap pixmap) {
    Texture texture = new Texture(pixmap);
    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    return flip(new TextureRegion(texture));
  }

  /**
   * Flips region vertically so images stay upright under the y-down camera.
   *
   * @param region Region to flip
   * @return Same region instance
   */
  public static TextureRegion flip(TextureRegion region) {
    region.flip(false, true);
    return region;
  }
}
