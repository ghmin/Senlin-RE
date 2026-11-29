/*
 * Weather.java
 *
 * Copyright 2017 Dariusz Sikora <dev@isangeles.pl>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301, USA.
 *
 *
 */
package pl.isangeles.senlin.core.day;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.Sound;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import pl.isangeles.senlin.data.save.SaveElement;
import pl.isangeles.senlin.util.AConnector;
import pl.isangeles.senlin.util.Settings;

/**
 * Class for game world weather(graphical and sound effects)
 *
 * <p>Rain rendering: the original data ships a 1920x1080 four-frame texture
 * that is a DENSE full-screen noise field of blue dots (~11% coverage, more
 * than 60 000 dots per frame). Drawn stretched over the window it reads as
 * blue static noise ("too dense / wrong color"), not as rain. Replaced with
 * a lightweight procedural rain field: sparse translucent pale-blue streaks
 * falling at slightly different speeds, resolution independent, advanced in
 * update() (so it freezes on pause exactly like the rest of the game).
 *
 * @author Isangeles
 */
class Weather implements SaveElement {
  /** Streaks per 1920x1080 design frame. */
  private static final int STREAKS = 120;
  /** Streak color: pale blue-white, semi-transparent. */
  private static final pl.isangeles.senlin.engine.Color STREAK_COLOR =
      new pl.isangeles.senlin.engine.Color(0.72f, 0.82f, 1.0f, 0.55f);

  private Sound rainSound;
  private WeatherType type;
  private int timer;
  private int effectTime;
  private final List<Streak> streaks = new ArrayList<>();
  private final Random rng = new Random();

  /** Single falling rain streak (design-resolution space). */
  private static final class Streak {
    float x;
    float y;
    float speed;
    float len;
    float shade; // 0.6..1.0 brightness multiplier for depth effect
  }

  /**
   * Weather constructor
   *
   * @throws GameException
   * @throws IOException
   */
  public Weather() throws GameException, IOException {
    rainSound = new Sound(AConnector.getInput("effects/rain01.ogg"), "rain01.ogg");
    type = WeatherType.SUN;
  }
  /**
   * Draws current weather
   *
   * @param x
   * @param y
   */
  public void draw(float x, float y) {
    if (type != WeatherType.RAIN) return;
    Painter painter = Painter.active();
    if (painter == null) return;
    float resW = Settings.getResolution()[0];
    float resH = Settings.getResolution()[1];
    if (streaks.isEmpty()) {
      // spawn once per rain start, spread over the design resolution
      for (int i = 0; i < STREAKS; i++) {
        Streak s = new Streak();
        respawn(s, resW, resH);
        s.y = rng.nextFloat() * resH;
        streaks.add(s);
      }
    }
    for (Streak s : streaks) {
      float len = s.len;
      float alpha = STREAK_COLOR.a * s.shade;
      pl.isangeles.senlin.engine.Color c =
          new pl.isangeles.senlin.engine.Color(
              STREAK_COLOR.r * s.shade, STREAK_COLOR.g * s.shade, STREAK_COLOR.b, alpha);
      // two stacked 2px segments with a slight x offset = subtle slant,
      // keeps the pixel-art look without any rotation machinery
      painter.drawSolidRect(s.x, s.y, 2f, len * 0.6f, c);
      painter.drawSolidRect(s.x + 2f, s.y + len * 0.6f, 2f, len * 0.4f, c);
    }
  }
  /**
   * Updates weather
   *
   * @param delta Time between updates
   */
  public void update(int delta) {
    if (type == WeatherType.RAIN) {
      float resH = Settings.getResolution()[1];
      float d = Math.min(delta, 100) / 1000f; // clamp huge frame gaps
      for (Streak s : streaks) {
        s.y += s.speed * d;
        if (s.y > resH) respawn(s, Settings.getResolution()[0], resH);
      }
      timer += delta;
    }
    if (timer >= effectTime) {
      rainSound.stop();
      type = WeatherType.SUN;
    }
  }
  /** Places a streak above the top edge with randomized speed/length. */
  private void respawn(Streak s, float resW, float resH) {
    s.x = rng.nextFloat() * resW;
    s.y = -30f - rng.nextFloat() * 40f;
    s.speed = 550f + rng.nextFloat() * 350f; // px/s in design space
    s.len = 14f + rng.nextFloat() * 14f;
    s.shade = 0.6f + rng.nextFloat() * 0.4f;
  }
  /**
   * Starts raining animation and raining sound effect
   *
   * @param howLong Rain duration
   */
  public void startRaining(int howLong) {
    type = WeatherType.RAIN;
    effectTime = howLong;
    timer = 0;
    streaks.clear(); // respawn field for the new resolution if it changed
    rainSound.loop(1.0f, Settings.getEffectsVol());
  }
  /**
   * Sets specified weather effect
   *
   * @param type Weather effect type
   * @param timerState State of weather effect timer
   * @param howLong Duration of weather effect
   */
  public void setWeatherEffect(WeatherType type, int timerState, int howLong) {
    switch (type) {
      case RAIN:
        startRaining(howLong);
        timer = timerState;
        return;
      default:
        return;
    }
  }
  /**
   * Checks if rain effect is active
   *
   * @return True if rain effect is active, false otherwise
   */
  public boolean isRaining() {
    return type == WeatherType.RAIN;
  }

  @Override
  public String toString() {
    return type.getName();
  }
  /* (non-Javadoc)
   * @see pl.isangeles.senlin.data.save.SaveElement#getSave(org.w3c.dom.Document)
   */
  @Override
  public Element getSave(Document doc) {
    Element weatherE = doc.createElement("weather");
    weatherE.setAttribute("timer", timer + "");
    weatherE.setAttribute("to", effectTime + "");
    weatherE.setTextContent(type.getId());
    return weatherE;
  }
}
