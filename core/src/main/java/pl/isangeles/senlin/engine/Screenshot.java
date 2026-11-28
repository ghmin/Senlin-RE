/*
 * Screenshot.java
 *
 * Screenshot support, replaces org.newdawn.slick.imageout.ImageOut.
 * Reads frame buffer via glReadPixels and writes PNG through PixmapIO.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import java.io.File;

/** Screenshot writer (PNG). */
public final class Screenshot {
  private Screenshot() {}

  /**
   * Writes current frame buffer to PNG file.
   *
   * @param file Target file
   */
  public static void write(File file) {
    Pixmap pixmap =
        new Pixmap(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), Pixmap.Format.RGBA8888);
    Gdx.gl.glReadPixels(
        0,
        0,
        Gdx.graphics.getWidth(),
        Gdx.graphics.getHeight(),
        Gdx.gl20.GL_RGBA,
        Gdx.gl20.GL_UNSIGNED_BYTE,
        pixmap.getPixels());
    // OpenGL rows are bottom-up, PNG expects top-down: flip rows
    flipVertically(pixmap);
    PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pixmap);
    pixmap.dispose();
  }

  /**
   * Flips pixmap rows vertically.
   *
   * @param pixmap Pixmap to flip in place
   */
  private static void flipVertically(Pixmap pixmap) {
    int width = pixmap.getWidth();
    int height = pixmap.getHeight();
    for (int y = 0; y < height / 2; y++) {
      for (int x = 0; x < width; x++) {
        int top = pixmap.getPixel(x, y);
        int bottom = pixmap.getPixel(x, height - 1 - y);
        pixmap.drawPixel(x, y, bottom);
        pixmap.drawPixel(x, height - 1 - y, top);
      }
    }
  }
}
