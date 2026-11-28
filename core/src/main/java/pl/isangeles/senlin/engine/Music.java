/*
 * Music.java
 *
 * Music track backed by libGDX Music (com.badlogic.gdx.audio.Music).
 * Replaces org.newdawn.slick.Music; constructed from input streams
 * (audio files come from the data/aData archive at runtime).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Loopable music track, libGDX implementation. */
public class Music {
  private final com.badlogic.gdx.audio.Music music;
  private final String ref;

  /**
   * Creates music track from stream.
   *
   * @param stream Audio data stream (ogg)
   * @param ref Track reference name
   * @throws GameException On load failure
   */
  public Music(InputStream stream, String ref) throws GameException {
    this.ref = ref;
    this.music = Gdx.audio.newMusic(toHandle(stream, ref));
  }

  /**
   * Plays track with given pitch and volume. Pitch is ignored
   * (libGDX Music does not support pitch shifting; only volume applies).
   *
   * @param pitch Playback pitch (kept for API compatibility, unused)
   * @param volume Playback volume (0.0-1.0)
   */
  public void play(float pitch, float volume) {
    music.setVolume(volume);
    music.setLooping(false);
    music.play();
  }

  /** Plays track once with default settings. */
  public void play() {
    play(1f, 1f);
  }

  /** Plays track in loop. */
  public void loop() {
    music.setLooping(true);
    music.play();
  }

  /** Stops playback and rewinds. */
  public void stop() {
    music.stop();
  }

  /** Pauses playback. */
  public void pause() {
    music.pause();
  }

  /** Resumes playback. */
  public void resume() {
    music.play();
  }

  /**
   * Sets playback position.
   *
   * @param position Position in seconds
   */
  public void setPosition(float position) {
    music.setPosition(position);
  }

  /**
   * Returns current playback position.
   *
   * @return Position in seconds
   */
  public float getPosition() {
    return music.getPosition();
  }

  /**
   * Returns true if track is currently playing.
   *
   * @return True if playing
   */
  public boolean isPlaying() {
    return music.isPlaying();
  }

  /**
   * Returns true if track is currently playing (Slick Music.playing() mirror).
   *
   * @return True if playing
   */
  public boolean playing() {
    return music.isPlaying();
  }

  /**
   * Sets playback volume.
   *
   * @param volume Volume (0.0-1.0)
   */
  public void setVolume(float volume) {
    music.setVolume(volume);
  }

  /**
   * Returns track reference name.
   *
   * @return Reference name
   */
  public String getRef() {
    return ref;
  }

  /** Disposes underlying music. */
  public void dispose() {
    music.dispose();
  }

  /**
   * Writes stream to temp file and wraps into FileHandle (libGDX audio
   * loaders need a file; audio streams come from the data archive).
   *
   * @param stream Audio data
   * @param ref Reference name
   * @return File handle to temp file
   * @throws GameException On IO failure
   */
  static FileHandle toHandle(InputStream stream, String ref) throws GameException {
    try {
      String suffix = ref.toLowerCase().endsWith(".ogg") ? ".ogg" : ".wav";
      File temp = Files.createTempFile("senlin_", suffix).toFile();
      temp.deleteOnExit();
      Files.copy(stream, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
      return Gdx.files.absolute(temp.getAbsolutePath());
    } catch (IOException e) {
      throw new GameException("Unable to buffer audio: " + ref, e);
    }
  }
}
