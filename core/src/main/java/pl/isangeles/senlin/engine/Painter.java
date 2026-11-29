/*
 * Painter.java
 *
 * Rendering facade replacing org.newdawn.slick.Graphics.
 * Implemented directly on libGDX SpriteBatch; manages the single batch
 * per frame, camera transforms (translate/scale used by GameWorld and
 * the map window) and frame lifecycle.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

/**
 * Single active painter per frame. Game code draws through {@link Image}
 * and {@link TextFont} which both delegate to the active painter.
 */
public final class Painter {
  private static Painter activePainter;

  private final SpriteBatch batch;
  private final OrthographicCamera camera;
  private final int designWidth;
  private final int designHeight;

  // transform state (slick Graphics semantics: translate then scale)
  private float translateX;
  private float translateY;
  private float scaleX = 1f;
  private float scaleY = 1f;
  private Matrix4 transform;

  private boolean batchOpen;
  private com.badlogic.gdx.graphics.Texture solidTexture;

  /**
   * Creates painter for given design resolution.
   *
   * @param batch Sprite batch owned by the application
   * @param camera Orthographic camera (y-down, design resolution)
   */
  public Painter(SpriteBatch batch, OrthographicCamera camera, int designWidth, int designHeight) {
    this.batch = batch;
    this.camera = camera;
    this.designWidth = designWidth;
    this.designHeight = designHeight;
    transform = new Matrix4();
    pl.isangeles.senlin.util.Diag.watchBatch(batch);
  }

  /** Returns painter active in current frame. */
  public static Painter active() {
    return activePainter;
  }

  /** Sets painter active for current frame. */
  static void setActive(Painter painter) {
    activePainter = painter;
  }

  /** Returns painter camera. */
  public OrthographicCamera getCamera() {
    return camera;
  }

  /** Returns design width (game resolution from game.conf). */
  public int getWidth() {
    return designWidth;
  }

  /** Returns design height (game resolution from game.conf). */
  public int getHeight() {
    return designHeight;
  }

  /**
   * Starts frame: resets transform, marks painter active. The batch is opened
   * lazily on first draw operation.
   */
  public void beginFrame() {
    setActive(this);
    translateX = 0f;
    translateY = 0f;
    scaleX = 1f;
    scaleY = 1f;
    transform.idt();
    batchOpen = false;
    // IMPORTANT: clear the framebuffer EVERY frame. Game states only repaint
    // the pixels they actually cover (the map covers less than the window when
    // zoomed out, beyond-map background is never painted); without the clear,
    // stale content from previous frames accumulated there - the "phantom
    // strip" of old zoom-1 map pixels plus hundreds of accumulated rain
    // streaks on the right edge of the screen. The Slick2D original implicitly
    // repainted the full window every frame (its light-map window equals the
    // window size at zoom 1), so the missing clear went unnoticed there.
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
  }

  /**
   * Finishes frame: closes batch if still open. Must be called after all
   * render code of the frame has finished.
   */
  public void endFrame() {
    if (batchOpen) {
      batch.end();
      batchOpen = false;
    }
    if (activePainter == this) {
      setActive(null);
    }
  }

  /** Ensures batch is open and current transform applied (internal). */
  void ensureBatch() {
    if (!batchOpen) {
      // projection must come from the game camera (y-down, design resolution);
      // leaving it as the SpriteBatch default (y-up window pixels) breaks
      // every draw call when combined with the transform matrix below
      batch.setProjectionMatrix(camera.combined);
      // transform matrix carries ONLY the slick-style translate/scale state,
      // never the camera combined matrix (that would project twice)
      batch.setTransformMatrix(transform());
      pl.isangeles.senlin.util.Diag.auditProjection(
          "painter", camera.combined, designWidth, designHeight);
      batch.begin();
      // defense in depth: every batch start gets a clean white tint, so a
      // forgotten color restore can darken at most the rest of one frame
      batch.setColor(1f, 1f, 1f, 1f);
      batchOpen = true;
    }
  }

  /** Restarts batch with updated transform matrix (internal). */
  private void applyTransform() {
    if (batchOpen) {
      batch.end();
      batchOpen = false;
    }
    ensureBatch();
  }

  /** Builds current transform matrix (translate * scale only, camera stays in projection). */
  private Matrix4 transform() {
    transform.idt();
    transform.translate(translateX, translateY, 0f);
    transform.scale(scaleX, scaleY, 1f);
    return transform;
  }

  /**
   * Draws texture region (all engine images end here, internal).
   *
   * @param region Texture region with pre-flipped v coordinates
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Draw width
   * @param height Draw height
   * @param color Tint color or null
   */
  void drawRegion(
      com.badlogic.gdx.graphics.g2d.TextureRegion region,
      float x,
      float y,
      float width,
      float height,
      com.badlogic.gdx.graphics.Color color) {
    ensureBatch();
    if (color != null) {
      // IMPORTANT: SpriteBatch.getColor() returns its internal Color instance
      // and setColor(Color) mutates that SAME instance, so the classic
      //   old = batch.getColor(); batch.setColor(tint); draw; batch.setColor(old);
      // pattern restores nothing (old IS batch color). Every tinted draw would
      // darken all following draws permanently (the "dark UI" bug).
      // Copy the color before overwriting.
      com.badlogic.gdx.graphics.Color old = new com.badlogic.gdx.graphics.Color(batch.getColor());
      batch.setColor(color);
      batch.draw(region, x, y, width, height);
      batch.setColor(old);
    } else {
      batch.draw(region, x, y, width, height);
    }
  }

  /**
   * Draws rotated texture region (rotation around region center, internal).
   *
   * @param region Texture region
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Draw width
   * @param height Draw height
   * @param degrees Rotation angle in degrees
   * @param color Tint color or null
   */
  void drawRotated(
      com.badlogic.gdx.graphics.g2d.TextureRegion region,
      float x,
      float y,
      float width,
      float height,
      float degrees,
      com.badlogic.gdx.graphics.Color color) {
    ensureBatch();
    com.badlogic.gdx.graphics.g2d.Sprite sprite = new com.badlogic.gdx.graphics.g2d.Sprite(region);
    sprite.setOrigin(width / 2f, height / 2f);
    sprite.setRotation(degrees);
    if (color != null) {
      sprite.setColor(color);
    }
    sprite.setBounds(x, y, width, height);
    sprite.draw(batch);
  }

  /**
   * Draws text with baseline position adjusted by the caller (internal).
   *
   * @param font Bitmap font
   * @param text Text to draw
   * @param x Position on x axis
   * @param y Baseline position on y axis
   */
  void drawText(BitmapFont font, String text, float x, float y) {
    ensureBatch();
    font.draw(batch, text, x, y);
  }

  /** Clears frame buffer with black color (slick Graphics.clear()). */
  public void clear() {
    if (batchOpen) {
      batch.end();
      batchOpen = false;
    }
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
  }

  /**
   * Scales subsequent drawing (slick Graphics.scale(sx, sy)).
   *
   * @param sx Scale factor on x axis
   * @param sy Scale factor on y axis
   */
  public void scale(float sx, float sy) {
    scaleX *= sx;
    scaleY *= sy;
    applyTransform();
  }

  /**
   * Translates subsequent drawing (slick Graphics.translate(tx, ty)).
   *
   * @param tx Translation on x axis
   * @param ty Translation on y axis
   */
  public void translate(float tx, float ty) {
    translateX += tx;
    translateY += ty;
    applyTransform();
  }

  /** Resets scale and translation (slick Graphics.resetTransform()). */
  public void resetTransform() {
    translateX = 0f;
    translateY = 0f;
    scaleX = 1f;
    scaleY = 1f;
    applyTransform();
  }

  /** Flushes all pending draw calls. */
  public void flush() {
    if (batchOpen) {
      batch.end();
      batchOpen = false;
    }
  }

  /**
   * Copies current frame buffer into pixmap (slick Graphics.copyArea replacement).
   *
   * @return Pixmap with frame buffer content
   */
  public com.badlogic.gdx.graphics.Pixmap copyArea() {
    flush();
    com.badlogic.gdx.graphics.Pixmap pixmap =
        new com.badlogic.gdx.graphics.Pixmap(
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight(),
            com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
    Gdx.gl.glReadPixels(
        0,
        0,
        Gdx.graphics.getWidth(),
        Gdx.graphics.getHeight(),
        GL20.GL_RGBA,
        GL20.GL_UNSIGNED_BYTE,
        pixmap.getPixels());
    return pixmap;
  }

  /** Returns owning sprite batch. */
  public Batch getBatch() {
    return batch;
  }

  /** Ensures batch is open (public access for engine components). */
  public void ensureBatchPublic() {
    ensureBatch();
  }

  /**
   * Draws filled rectangle.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Rectangle width
   * @param height Rectangle height
   * @param color Fill color
   */
  public void drawSolidRect(float x, float y, float width, float height, Color color) {
    ensureBatch();
    // copy, see drawRegion: getColor()/setColor() alias the same instance
    com.badlogic.gdx.graphics.Color old = new com.badlogic.gdx.graphics.Color(batch.getColor());
    batch.setColor(color.r, color.g, color.b, color.a);
    batch.draw(solidTexture(), x, y, width, height);
    batch.setColor(old);
  }

  /**
   * Draws 1px rectangle border.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Rectangle width
   * @param height Rectangle height
   * @param color Border color
   */
  public void drawRect(float x, float y, float width, float height, Color color) {
    drawSolidRect(x, y, width, 1f, color);
    drawSolidRect(x, y + height - 1f, width, 1f, color);
    drawSolidRect(x, y, 1f, height, color);
    drawSolidRect(x + width - 1f, y, 1f, height, color);
  }

  /** Returns (lazily created) 1x1 white texture for solid shapes. */
  private com.badlogic.gdx.graphics.Texture solidTexture() {
    if (solidTexture == null) {
      com.badlogic.gdx.graphics.Pixmap pixmap =
          new com.badlogic.gdx.graphics.Pixmap(
              1, 1, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
      pixmap.setColor(1f, 1f, 1f, 1f);
      pixmap.fill();
      solidTexture = new com.badlogic.gdx.graphics.Texture(pixmap);
      pixmap.dispose();
    }
    return solidTexture;
  }
}
