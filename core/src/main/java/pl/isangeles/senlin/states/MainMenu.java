/*
 * MainMenu.java
 *
 * Copyright 2017-2018 Dariusz Sikora <dev@isangeles.pl>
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
package pl.isangeles.senlin.states;

import com.badlogic.gdx.Gdx;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.gui.visui.VisUi;
import java.awt.FontFormatException;
import java.io.IOException;

import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.audio.AudioPlayer;
import pl.isangeles.senlin.data.ABase;
import pl.isangeles.senlin.data.GBase;
import pl.isangeles.senlin.graphic.Sprite;
import pl.isangeles.senlin.gui.GameCursor;
import pl.isangeles.senlin.gui.visui.VisUi;
import pl.isangeles.senlin.util.*;

/**
 * Class for main menu of the game.
 * Layout is built with vis-ui (VisTable) instead of hardcoded coordinates:
 * adding a new menu entry is one table row, no position math.
 *
 * @author Isangeles
 */
public class MainMenu extends BasicGameState {
  private Sprite background;
  private Sprite logo;
  private VisTextButton buttNewGame, buttLoadGame, buttOptions, buttExit;
  private VisTable menuRoot;
  private boolean closeReq;
  private static AudioPlayer menuMusic = new AudioPlayer(); // one player for all menus states
  private static GameCursor cursor;

  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    try {
      GBase.load();
      ABase.load();
      if (!Settings.isHwCursor()) {
        cursor = new GameCursor(container);
        container.setMouseCursor(cursor, Math.round(10 * Settings.getScale()), 0);
      }
      background = new Sprite(GConnector.getInput("field/mainMenuBg.png"), "menuBg", false);
      logo = new Sprite(GConnector.getInput("field/logox3green.png"), "menuLogo", false);

      // ---- vis-ui menu column (replaces draw(0, y) coordinate layout) ----
      buttNewGame = menuButton(TConnector.getText("menu", "ngName"));
      buttLoadGame = menuButton(TConnector.getText("menu", "lgName"));
      buttOptions = menuButton(TConnector.getText("menu", "settName"));
      buttExit = menuButton(TConnector.getText("menu", "exitName"));

      buttNewGame.addListener(new UiAction(() -> game.enterState(1)));
      buttLoadGame.addListener(new UiAction(() -> game.enterState(7))); // LoadMenu (own id, see LoadMenu.getID)
      buttOptions.addListener(new UiAction(() -> game.enterState(3)));
      buttExit.addListener(new UiAction(() -> closeReq = true));

      menuRoot = new VisTable();
      menuRoot.top().left();
      menuRoot.defaults().left();
      menuRoot.add(menuColumn()).padLeft(40).padTop(430);
      VisUi.register("menu.newGame", buttNewGame);
      VisUi.register("menu.loadGame", buttLoadGame);
      VisUi.register("menu.settings", buttOptions);
      VisUi.register("menu.exit", buttExit);

      menuMusic.add("special", "mainTheme.ogg");
      menuMusic.addAll("special");

      // diagnostic: texture integrity of every menu asset
      Diag.tex("menu.background", background.getRegion().getTexture());
      Diag.tex("menu.logo", logo.getRegion().getTexture());

      // starts music in background
      Thread musicBg =
          new Thread() {
            public void run() {
              menuMusic.play(1.0f, Settings.getMusicVol(), "mainTheme.ogg");
            }
          };
      musicBg.start();
    } catch (IOException | FontFormatException e) {
      e.printStackTrace();
    }
  }

  /**
   * Builds the vertical column of menu buttons (vis-ui layout, sizes and
   * spacing come from the table, not from coordinate math).
   */
  private VisTable menuColumn() {
    VisTable col = new VisTable();
    float w = 280, h = 56, gap = 18;
    col.add(buttNewGame).size(w, h).padBottom(gap).row();
    col.add(buttLoadGame).size(w, h).padBottom(gap).row();
    col.add(buttOptions).size(w, h).padBottom(gap).row();
    col.add(buttExit).size(w, h).row();
    return col;
  }

  /** Creates a menu button with uniform size/label. */
  private VisTextButton menuButton(String label) {
    return new VisTextButton(label);
  }

  @Override
  public void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException {
    // background + logo are plain sprites (drawn under the vis-ui stage)
    background.drawFullScreen();
    logo.draw(0, 0, true);
  }

  @Override
  public void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException {
    if (closeReq) container.exit();
  }

  @Override
  public int getID() {
    return 0;
  }

  @Override
  protected VisTable visUiRoot() {
    return menuRoot;
  }

  public void replayMusic() {
    menuMusic.stop();
    menuMusic.playRandom(1.0f, Settings.getMusicVol());
  }

  public static AudioPlayer getMusicPlayer() {
    return menuMusic;
  }
}
