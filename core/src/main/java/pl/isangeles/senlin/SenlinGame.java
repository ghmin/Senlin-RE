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
   * Headless UI-flow reproduction: simulates the exact click sequence of the
   * reported bug (menu -> settings -> back / new game / load game) and takes
   * framebuffer snapshots at every step. Activated via -Ddiag.autopilot=true.
   */
  private void autopilot(GameContainer container) {
    if (!Boolean.getBoolean("diag.autopilot")) return;
    Gdx.app.log("DIAG", "autopilot armed");
    pl.isangeles.senlin.engine.GameInput input = container.getInput();
    java.util.function.BiConsumer<Integer, int[]> click =
        (frame, pos) ->
            Diag.at(
                frame,
                () -> {
                  Gdx.app.log("DIAG", "autopilot: touchDown at " + pos[0] + "," + pos[1]);
                  input.touchDown(pos[0], pos[1], 0, 0);
                });
    java.util.function.BiConsumer<Integer, int[]> release =
        (frame, pos) ->
            Diag.at(
                frame,
                () -> {
                  Gdx.app.log("DIAG", "autopilot: touchUp at " + pos[0] + "," + pos[1]);
                  input.touchUp(pos[0], pos[1], 0, 0);
                });

    Diag.at(90, () -> Diag.shot("01-mainmenu-initial"));
    // Settings (buttOptions at (0,640) 374x48)
    click.accept(100, new int[] {180, 660});
    release.accept(104, new int[] {180, 660});
    Diag.at(115, () -> Diag.shot("02-settings"));
    // Settings back button at BL(40,120) -> (32,804) 28x28
    click.accept(125, new int[] {46, 818});
    release.accept(129, new int[] {46, 818});
    Diag.at(145, () -> Diag.shot("03-mainmenu-after-back"));
    // New game (buttNewGame at (0,400))
    click.accept(155, new int[] {180, 420});
    release.accept(159, new int[] {180, 420});
    Diag.at(175, () -> Diag.shot("04-newgame"));
    // New game back at BL(80,100) -> (64,820)
    click.accept(185, new int[] {78, 834});
    release.accept(189, new int[] {78, 834});
    // Load game (buttLoadGame at (0,520))
    click.accept(200, new int[] {180, 540});
    release.accept(204, new int[] {180, 540});
    Diag.at(220, () -> Diag.shot("05-loadmenu"));
    // Load menu back at (496,618) 56x28
    click.accept(230, new int[] {520, 630});
    release.accept(234, new int[] {520, 630});
    Diag.at(250, () -> Diag.shot("06-mainmenu-final"));
    Diag.at(265, Gdx.app::exit);
  }
}
