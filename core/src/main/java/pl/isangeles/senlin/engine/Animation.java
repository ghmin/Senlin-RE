/*
 * Animation.java
 *
 * Frame animation backed by libGDX TextureRegions.
 * Replaces org.newdawn.slick.Animation with the method surface used by
 * SimpleAnim/AnimObject (auto update, draw, frame access).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Frame animation, libGDX implementation with Slick2D API surface. */
public class Animation {
  private final com.badlogic.gdx.graphics.g2d.TextureRegion[] frames;
  // original frame instances passed by the caller (often Sprite subclasses);
  // getCurrentFrame()/getFrame() must return THESE, not fresh Image wrappers:
  // game code (e.g. AnimObject.getCurrentSprite) casts the returned frame back
  // to Sprite, which crashed with ClassCastException when the animation was
  // wrapped into plain Image objects (Slick2D kept the original references)
  private final Image[] frameImages;
  private final long duration;
  private final int[] perFrameDurations;
  private final boolean autoUpdate;
  private int currentFrame;
  private long timer;

  /**
   * Creates animation from frames with uniform duration.
   *
   * @param frames Animation frames
   * @param duration Frame duration in milliseconds
   * @param autoUpdate True to advance automatically during draw calls
   */
  public Animation(Image[] frames, int duration, boolean autoUpdate) {
    this.frames = new com.badlogic.gdx.graphics.g2d.TextureRegion[frames.length];
    for (int i = 0; i < frames.length; i++) {
      this.frames[i] = frames[i].getRegion();
    }
    this.frameImages = frames.clone();
    this.duration = Math.max(1, duration);
    this.perFrameDurations = null;
    this.autoUpdate = autoUpdate;
    this.timer = 0;
    this.currentFrame = 0;
  }

  /**
   * Creates animation with per-frame durations (slick Animation(Image[], int[]) mirror).
   *
   * @param frames Animation frames
   * @param durations Frame durations in milliseconds
   */
  public Animation(Image[] frames, int[] durations) {
    this(frames, durations, false);
  }

  /**
   * Creates animation with per-frame durations.
   *
   * @param frames Animation frames
   * @param durations Frame durations in milliseconds
   * @param autoUpdate True to advance automatically during draw calls
   */
  public Animation(Image[] frames, int[] durations, boolean autoUpdate) {
    this.frames = new com.badlogic.gdx.graphics.g2d.TextureRegion[frames.length];
    for (int i = 0; i < frames.length; i++) {
      this.frames[i] = frames[i].getRegion();
    }
    this.frameImages = frames.clone();
    this.duration = 0; // per-frame mode
    this.perFrameDurations = durations.clone();
    this.autoUpdate = autoUpdate;
    this.timer = 0;
    this.currentFrame = 0;
  }

  /**
   * Creates animation from regions (internal use).
   *
   * @param frames Animation frame regions
   * @param duration Frame duration in milliseconds
   * @param autoUpdate True to advance automatically during draw calls
   */
  Animation(
      com.badlogic.gdx.graphics.g2d.TextureRegion[] frames, int duration, boolean autoUpdate) {
    this.frames = frames;
    this.frameImages = new Image[frames.length];
    for (int i = 0; i < frames.length; i++) {
      this.frameImages[i] = new Image(frames[i]);
    }
    this.duration = Math.max(1, duration);
    this.perFrameDurations = null;
    this.autoUpdate = autoUpdate;
    this.timer = 0;
    this.currentFrame = 0;
  }

  /**
   * Advances animation by given time.
   *
   * @param delta Time in milliseconds since last update
   */
  public void update(int delta) {
    if (frames.length <= 1) {
      return;
    }
    timer += delta;
    if (perFrameDurations != null) {
      while (timer >= perFrameDurations[currentFrame % perFrameDurations.length]) {
        timer -= perFrameDurations[currentFrame % perFrameDurations.length];
        currentFrame = (currentFrame + 1) % frames.length;
      }
    } else {
      while (timer >= duration) {
        timer -= duration;
        currentFrame = (currentFrame + 1) % frames.length;
      }
    }
  }

  /**
   * Draws current frame at given position.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public void draw(float x, float y) {
    draw(x, y, getWidth(), getHeight());
  }

  /**
   * Draws current frame with explicit size.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Draw width
   * @param height Draw height
   */
  public void draw(float x, float y, float width, float height) {
    if (autoUpdate) {
      update(Math.round(com.badlogic.gdx.Gdx.graphics.getDeltaTime() * 1000f));
    }
    Painter.active().drawRegion(frames[currentFrame], x, y, width, height, null);
  }

  /**
   * Returns current frame as image.
   *
   * @return Current frame
   */
  public Image getCurrentFrame() {
    // original caller-supplied instance (Sprite subclass preserved)
    return frameImages[currentFrame];
  }

  /**
   * Returns frame with given index.
   *
   * @param index Frame index
   * @return Frame image
   */
  public Image getFrame(int index) {
    return frameImages[index];
  }

  /**
   * Returns index of current frame (slick Animation.getFrame() mirror).
   *
   * @return Current frame index
   */
  public int getFrame() {
    return currentFrame;
  }

  /**
   * Returns frame count.
   *
   * @return Number of frames
   */
  public int getFrameCount() {
    return frames.length;
  }

  /**
   * Returns true if animation displayed last frame.
   *
   * @return True on last frame
   */
  public boolean isLastFrame() {
    return currentFrame == frames.length - 1;
  }

  /**
   * Returns true if animation is on last frame and stopped (non-looping).
   *
   * @return True if stopped at last frame
   */
  public boolean isStopped() {
    return !autoUpdate && isLastFrame() && timer >= duration;
  }

  /** Restarts animation from first frame. */
  public void restart() {
    currentFrame = 0;
    timer = 0;
  }

  /**
   * Enables or disables auto update (slick Animation.setLooping mirror,
   * looping is equivalent to continuous auto update here).
   *
   * @param loop True to keep animating
   */
  public void setLooping(boolean loop) {
    if (loop) {
      restart();
    }
  }

  /** Stops animation (resets to first frame). */
  public void stop() {
    restart();
  }

  /**
   * Returns current frame width.
   *
   * @return Frame width
   */
  public int getWidth() {
    return frames[currentFrame].getRegionWidth();
  }

  /**
   * Returns current frame height.
   *
   * @return Frame height
   */
  public int getHeight() {
    return frames[currentFrame].getRegionHeight();
  }
}
