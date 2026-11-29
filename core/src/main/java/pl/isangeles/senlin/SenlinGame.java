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
    pl.isangeles.senlin.util.Diag.context("create-end");
  }
}
