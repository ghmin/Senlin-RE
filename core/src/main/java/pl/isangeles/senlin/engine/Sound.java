/*
 * Sound.java
 *
 * Sound effect backed by libGDX Sound (com.badlogic.gdx.audio.Sound).
 * Replaces org.newdawn.slick.Sound; constructed from input streams
 * (effect files come from the data/aData archive at runtime).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;

/** Short sound effect, libGDX implementation. */
public class Sound {
  private final com.badlogic.gdx.audio.Sound sound;
  private final String ref;
  private long playingId = -1;

  /**
   * Creates sound effect from stream.
   *
   * @param stream Audio data stream (ogg/wav)
   * @param ref Sound reference name
   * @throws GameException On load failure
   */
  public Sound(java.io.InputStream stream, String ref) throws GameException {
    this.ref = ref;
    this.sound = Gdx.audio.newSound(Music.toHandle(stream, ref));
  }

  /**
   * Plays sound with given pitch and volume.
   *
   * @param pitch Playback pitch (1.0 = normal)
   * @param volume Playback volume (0.0-1.0)
   */
  public void play(float pitch, float volume) {
    playingId = sound.play(volume, pitch, 0f);
  }

  /** Plays sound once with default settings. */
  public void play() {
    play(1f, 1f);
  }

  /** Plays sound in loop. */
  public void loop() {
    playingId = sound.loop();
  }

  /**
   * Plays sound in loop with given pitch and volume.
   *
   * @param pitch Playback pitch (1.0 = normal)
   * @param volume Playback volume (0.0-1.0)
   */
  public void loop(float pitch, float volume) {
    playingId = sound.loop(volume, pitch, 0f);
  }

  /** Stops playback. */
  public void stop() {
    if (playingId != -1) {
      sound.stop(playingId);
    }
  }

  /**
   * Returns true if sound is currently playing (slick Sound.playing() mirror).
   *
   * @return True if playing
   */
  public boolean playing() {
    // libGDX Sound has no per-instance playing query; approximate via last play id
    return playingId != -1;
  }

  /**
   * Returns sound reference name.
   *
   * @return Reference name
   */
  public String getRef() {
    return ref;
  }

  /** Disposes underlying sound. */
  public void dispose() {
    sound.dispose();
  }
}
