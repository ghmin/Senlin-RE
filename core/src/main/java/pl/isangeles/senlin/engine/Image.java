/*
 * Image.java
 *
 * Engine image backed by libGDX TextureRegion + SpriteBatch draws.
 * Replaces org.newdawn.slick.Image; subclasses (InterfaceObject and the
 * whole GUI tree) keep working because constructor and method signatures
 * follow the Slick2D surface used by the game.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import java.io.InputStream;

/**
 * Drawable image. Draw calls are forwarded to the {@link Painter} active in
 * the current frame, so images can be drawn exactly like in Slick2D
 * (immediate mode, objects draw themselves).
 */
public class Image {
  protected com.badlogic.gdx.graphics.g2d.TextureRegion region;
  private float posX;
  private float posY;
  private float alpha = 1f;
  private float rotation;
  private String name;
  private String sourceRef;

  /**
   * Creates image from path inside data directory or assets root.
   *
   * @param path Path to image file
   * @throws GameException On load failure
   */
  public Image(String path) throws GameException {
    this.region = TextureLoader.load(path);
    this.sourceRef = path;
  }

  /**
   * Creates image from input stream (e.g. data archive entry).
   *
   * @param stream Image data stream
   * @param ref Reference name
   * @param flipped Kept for API compatibility (regions are normalized on load)
   * @throws GameException On load failure
   */
  public Image(InputStream stream, String ref, boolean flipped) throws GameException {
    this.region = TextureLoader.load(stream, ref);
    this.sourceRef = ref;
  }

  /**
   * Copy constructor, mirrors Slick Image(Image).
   *
   * @param other Source image
   */
  public Image(Image other) {
    this.region = other.region;
    this.posX = other.posX;
    this.posY = other.posY;
    this.alpha = other.alpha;
    this.rotation = other.rotation;
    this.name = other.name;
    this.sourceRef = other.sourceRef;
  }

  /** Default constructor for subclasses that set the region themselves. */
  protected Image() {}

  /**
   * Creates image around existing texture region (internal use).
   *
   * @param region Texture region
   */
  Image(com.badlogic.gdx.graphics.g2d.TextureRegion region) {
    this.region = region;
  }

  /** Draws image at its current position. */
  public void draw() {
    draw(posX, posY, 1f, null);
  }

  /**
   * Draws image at given position.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public void draw(float x, float y) {
    draw(x, y, 1f, null);
  }

  /**
   * Draws image at given position with color filter.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param filter Filter color
   */
  public void draw(float x, float y, Color filter) {
    draw(x, y, 1f, filter);
  }

  /**
   * Draws scaled image.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param scale Scale factor
   */
  public void draw(float x, float y, float scale) {
    draw(x, y, getWidth() * scale, getHeight() * scale, null);
  }

  /**
   * Draws scaled image with color filter.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param scale Scale factor
   * @param filter Filter color
   */
  public void draw(float x, float y, float scale, Color filter) {
    draw(x, y, getWidth() * scale, getHeight() * scale, filter);
  }

  /**
   * Draws image with explicit size.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Draw width
   * @param height Draw height
   */
  public void draw(float x, float y, float width, float height) {
    draw(x, y, width, height, null);
  }

  /**
   * Draws image with explicit size and color filter.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Draw width
   * @param height Draw height
   * @param filter Filter color
   */
  public void draw(float x, float y, float width, float height, Color filter) {
    com.badlogic.gdx.graphics.Color tint =
            filter != null
                    ? new com.badlogic.gdx.graphics.Color(filter.r, filter.g, filter.b, filter.a * alpha)
                    : null;
    if (rotation != 0f) {
      Painter.active().drawRotated(region, x, y, width, height, rotation, tint);
    } else {
      Painter.active().drawRegion(region, x, y, width, height, tint);
    }
  }

  /**
   * Returns image width in pixels.
   *
   * @return Image width
   */
  public int getWidth() {
    return region.getRegionWidth();
  }

  /**
   * Returns image height in pixels.
   *
   * @return Image height
   */
  public int getHeight() {
    return region.getRegionHeight();
  }

  /**
   * Returns current x position.
   *
   * @return X position
   */
  public float getX() {
    return posX;
  }

  /**
   * Returns current y position.
   *
   * @return Y position
   */
  public float getY() {
    return posY;
  }

  /**
   * Sets draw position used by no-argument draw().
   *
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public void setPosition(float x, float y) {
    this.posX = x;
    this.posY = y;
  }

  /**
   * Sets image transparency.
   *
   * @param alpha Alpha (0.0-1.0)
   */
  public void setAlpha(float alpha) {
    this.alpha = alpha;
  }

  /**
   * Returns image transparency.
   *
   * @return Alpha (0.0-1.0)
   */
  public float getAlpha() {
    return alpha;
  }

  /**
   * Rotates image by given angle.
   *
   * @param angle Angle in degrees
   */
  public void rotate(float angle) {
    this.rotation += angle;
  }

  /**
   * Sets absolute rotation.
   *
   * @param angle Angle in degrees
   */
  public void setRotation(float angle) {
    this.rotation = angle;
  }

  /**
   * Returns current rotation.
   *
   * @return Angle in degrees
   */
  public float getRotation() {
    return rotation;
  }

  /**
   * Returns image name/reference.
   *
   * @return Image name
   */
  public String getName() {
    return name;
  }

  /**
   * Sets image name/reference.
   *
   * @param name Image name
   */
  public void setName(String name) {
    this.name = name;
  }

  /**
   * Returns source reference of this image (path or stream ref),
   * mirrors slick Image.getResourceReference().
   *
   * @return Source reference
   */
  public String getResourceReference() {
    return sourceRef != null ? sourceRef : (name != null ? name : "");
  }

  /**
   * Returns copy of this image.
   *
   * @return New image with same texture
   */
  public Image copy() {
    return new Image(this);
  }

  /**
   * Returns texture region (used by engine subsystems like animations).
   *
   * @return Texture region
   */
  public com.badlogic.gdx.graphics.g2d.TextureRegion getRegion() {
    return region;
  }

  /**
   * Returns a copy of the texture region oriented for standard libGDX scene2d
   * (vis-ui) rendering.
   *
   * Engine regions are flipY-ed at load time because the game painter uses a
   * y-down camera (Slick2D parity). The vis-ui Stage, however, renders with a
   * NORMAL y-up camera, so feeding it the engine region shows the image
   * vertically mirrored (the "upside-down portrait" bug). This method swaps
   * v/v2 back on a copy; the engine region itself is untouched.
   *
   * @return Region suitable for TextureRegionDrawable / scene2d widgets
   */
  public com.badlogic.gdx.graphics.g2d.TextureRegion getScene2dRegion() {
    com.badlogic.gdx.graphics.g2d.TextureRegion scene2d =
        new com.badlogic.gdx.graphics.g2d.TextureRegion(region);
    if (scene2d.isFlipY()) {
      scene2d.flip(false, true); // involution: restores y-up orientation
    }
    return scene2d;
  }

  /**
   * Replaces texture region of this image.
   *
   * @param region New texture region
   */
  protected void setRegion(com.badlogic.gdx.graphics.g2d.TextureRegion region) {
    this.region = region;
  }
}
