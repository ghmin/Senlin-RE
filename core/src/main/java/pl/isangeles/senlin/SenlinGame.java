/*
 * SenlinGame.java
 *
 * Copyright 2017-2020 Dariusz Sikora <dev@isangeles.pl>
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
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301, USA.
 *
 *
 */

package pl.isangeles.senlin;

import com.badlogic.gdx.Gdx;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.states.LoadMenu;
import pl.isangeles.senlin.states.MainMenu;
import pl.isangeles.senlin.states.NewGameMenu;
import pl.isangeles.senlin.states.SettingsMenu;
import pl.isangeles.senlin.states.GameWorld;
import pl.isangeles.senlin.util.Diag;

/**
 * Main game class, contains all game states.
 * Desktop bootstrap lives in the lwjgl3 module (DesktopLauncher).
 *
 * @author Isangeles
 */
public class SenlinGame extends StateBasedGame {
  public static final String VERSION = "0.1.4";

  /**
   * Creates game with given title.
   *
   * @param name Game title
   */
  public SenlinGame(String name) {
    super(name);

  }

  @Override
  public void initStatesList(GameContainer container) throws GameException {

    this.addState(new MainMenu());
    this.addState(new NewGameMenu());
    this.addState(new SettingsMenu());
    this.addState(new LoadMenu());
//    this.enterState(0);
    this.enterState(0);

//    var element = this.getState(0);
    var element = container;
    Gdx.app.log("Container is ",
            " W:" + element.getWidth() + " H:" + element.getHeight());
    Diag.context("create-end");

    autopilot(container);
  }

  /**
   * Headless UI-flow reproduction for the vis-ui menus + game world blur
   * check. Clicks are injected through the REAL input chain
   * (InputMultiplexer -> vis-ui Stage / GameInput) using widget bounds from
   * the VisUi diagnostic registry. Framebuffer snapshots at every step.
   * Activated via -Ddiag.autopilot=true.
   */
  private void autopilot(GameContainer container) {
    if (!Boolean.getBoolean("diag.autopilot")) return;
    Gdx.app.log("DIAG", "autopilot armed");

    java.util.function.Consumer<String> click =
        name -> {
          com.badlogic.gdx.scenes.scene2d.Actor a =
              pl.isangeles.senlin.gui.visui.VisUi.actor(name);
          if (a == null) {
            Gdx.app.error("DIAG", "autopilot: no actor registered as " + name);
            return;
          }
          com.badlogic.gdx.math.Vector2 c =
              a.localToStageCoordinates(
                  new com.badlogic.gdx.math.Vector2(a.getWidth() / 2f, a.getHeight() / 2f));
          // stage coords are y-up; the real input chain is y-down window px
          int x = Math.round(c.x);
          int y = Math.round(pl.isangeles.senlin.util.Settings.getResolution()[1] - c.y);
          Gdx.app.log("DIAG", "autopilot: click " + name + " at " + x + "," + y);
          com.badlogic.gdx.InputProcessor proc = Gdx.input.getInputProcessor();
          proc.mouseMoved(x, y);
          proc.touchDown(x, y, 0, 0);
          proc.touchUp(x, y, 0, 0);
        };

    java.util.function.BiConsumer<Integer, Runnable> at = Diag::at;

    // menu
    at.accept(70, () -> Diag.shot("10-mainmenu-visui"));
    // menu -> new game (real click through vis-ui stage)
    at.accept(80, () -> click.accept("menu.newGame"));
    at.accept(130, () -> Diag.shot("11-newgame-visui"));
    at.accept(140, () -> ((NewGameMenu) getState(1)).diagAutofill());
    at.accept(150, () -> click.accept("newgame.start"));
    // world load happens between frames; generous gaps
    at.accept(400, () -> Diag.shot("20-world-loading"));
    at.accept(800, () -> Diag.shot("21-gameworld"));
    // force rain to verify the weather overlay (issue: "rain barely visible")
    at.accept(
        810,
        () -> {
          pl.isangeles.senlin.core.day.Day day = ((GameWorld) getState(2)).getDay();
          day.setWeather(pl.isangeles.senlin.core.day.WeatherType.RAIN, 0, 999999);
          Diag.shot("27-gameworld-rain-start");
        });
    at.accept(900, () -> Diag.shot("28-gameworld-rain"));
    // open the in-game menu with ESC (real key event through the input
    // multiplexer) and verify the vis-ui window layer
    at.accept(
        910,
        () -> {
          com.badlogic.gdx.InputProcessor proc = Gdx.input.getInputProcessor();
          proc.keyDown(com.badlogic.gdx.Input.Keys.ESCAPE);
          proc.keyUp(com.badlogic.gdx.Input.Keys.ESCAPE);
        });
    at.accept(970, () -> Diag.shot("29-igmenu-visui"));
    at.accept(990, () -> click.accept("igmenu.resume"));
    at.accept(1010, () -> Diag.shot("30-igmenu-after-resume"));
    // vis-ui pilots: quest journal + wait window
    at.accept(1020, () -> ((GameWorld) getState(2)).diagOpenJournal());
    at.accept(1080, () -> Diag.shot("31-journal-visui"));
    at.accept(1090, () -> ((GameWorld) getState(2)).diagCloseVisWindows());
    at.accept(1100, () -> ((GameWorld) getState(2)).diagOpenWait());
    at.accept(1160, () -> Diag.shot("32-waitwindow-visui"));
    at.accept(1170, () -> ((GameWorld) getState(2)).diagCloseVisWindows());
    // return to main menu programmatically (world exit), then test the
    // settings/load screens and the back-to-menu transition (dark-screen bug)
    at.accept(1180, () -> enterState(0));
    at.accept(1250, () -> Diag.shot("22-mainmenu-after-world"));
    at.accept(1260, () -> click.accept("menu.settings"));
    at.accept(1320, () -> Diag.shot("23-settings-visui"));
    at.accept(1330, () -> click.accept("settings.back"));
    at.accept(1390, () -> Diag.shot("24-mainmenu-after-settings-back"));
    at.accept(1400, () -> click.accept("menu.loadGame"));
    at.accept(1470, () -> Diag.shot("25-loadmenu-visui"));
    at.accept(1480, () -> click.accept("load.back"));
    at.accept(1540, () -> Diag.shot("26-mainmenu-final"));
    at.accept(1570, Gdx.app::exit);
  }
}
