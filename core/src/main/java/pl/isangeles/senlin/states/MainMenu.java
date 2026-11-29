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
import pl.isangeles.senlin.engine.GameInput;
import java.awt.FontFormatException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.Keys;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.audio.AudioPlayer;
import pl.isangeles.senlin.data.ABase;
import pl.isangeles.senlin.data.GBase;
import pl.isangeles.senlin.graphic.Sprite;
import pl.isangeles.senlin.gui.*;
import pl.isangeles.senlin.util.*;

/**
 * Class for main menu of the game
 *
 * @author Isangeles
 */
public class MainMenu extends BasicGameState {
  private Sprite background;
  private Sprite logo;
  private Button buttNewGame, buttLoadGame, buttOptions, buttExit;
  private boolean closeReq;
  private boolean newGameReq;
  private boolean loadGameReq;
  private boolean settingsReq;
  private static AudioPlayer menuMusic = new AudioPlayer(); // one player for all menus states
  private static GameCursor cursor;
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#init(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame)
   */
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
      buttNewGame =
          new Button(
              GConnector.getInput("button/menuButtonLongG.png"),
              "menuButtLong",
              false,
              TConnector.getText("menu", "ngName"),
              container);
      buttLoadGame =
          new Button(
              GConnector.getInput("button/menuButtonLongG.png"),
              "menuButtLong",
              false,
              TConnector.getText("menu", "lgName"),
              container);
      buttOptions =
          new Button(
              GConnector.getInput("button/menuButtonLongG.png"),
              "menuButtLong",
              false,
              TConnector.getText("menu", "settName"),
              container);
      buttExit =
          new Button(
              GConnector.getInput("button/menuButtonLongG.png"),
              "menuButtLong",
              false,
              TConnector.getText("menu", "exitName"),
              container);
      menuMusic.add("special", "mainTheme.ogg");
      menuMusic.addAll("special");

      // diagnostic: texture integrity of every menu asset
      Diag.tex("menu.background", background.getRegion().getTexture());
      Diag.tex("menu.logo", logo.getRegion().getTexture());
      Diag.tex("menu.buttNewGame", buttNewGame.getRegion().getTexture());
      Diag.tex("menu.buttLoadGame", buttLoadGame.getRegion().getTexture());
      Diag.tex("menu.buttOptions", buttOptions.getRegion().getTexture());
      Diag.tex("menu.buttExit", buttExit.getRegion().getTexture());

      // starts music in background
      Thread musicBg =
          new Thread() {
            public void run() {
              menuMusic.play(1.0f, Settings.getMusicVol(), "mainTheme.ogg");
            }
          };
      musicBg.start();
      // menuMusic.play(1.0f, Settings.getMusicVol(), "mainTheme.ogg");
    } catch (IOException | FontFormatException e) {
      e.printStackTrace();
    }
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#render(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, org.newdawn.slick.Painter)
   */
  @Override
  public void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException {
    // diagnostic: element visibility / position / size sanity (checks real
    // drawn values; run logs against window 1600x900)
    Diag.uiOnce("menu.background", true, 0, 0, background.getWidth(), background.getHeight());
    Diag.uiOnce("menu.logo", true, 0, 0, logo.getWidth(), logo.getHeight());
    Diag.uiOnce("menu.buttNewGame", buttNewGame.isActive(), 0, 500, buttNewGame.getWidth(), buttNewGame.getHeight());
    Diag.uiOnce("menu.buttLoadGame", buttLoadGame.isActive(), 0, 650, buttLoadGame.getWidth(), buttLoadGame.getHeight());
    Diag.uiOnce("menu.buttOptions", buttOptions.isActive(), 0, 800, buttOptions.getWidth(), buttOptions.getHeight());
    Diag.uiOnce("menu.buttExit", buttExit.isActive(), 0, 950, buttExit.getWidth(), buttExit.getHeight());

    background.drawFullScreen();
    logo.draw(0, 0, true);
    buttNewGame.draw(0, 500);
    buttLoadGame.draw(0, 650);
    buttOptions.draw(0, 800);
    buttExit.draw(0, 950);

//    if(true){
//      List<Button> buttons=new ArrayList<>();
//      buttons.add(buttNewGame);
//      buttons.add(buttLoadGame);
//      buttons.add(buttOptions);
//      buttons.add(buttExit);
//      // TODO::排查 为什么 mainMenu无法显示出来。。。
//      for(var element : buttons){
//        Gdx.app.log("Debug", element.getName()+" X:" + element.getX() + " Y:" + element.getY() +
//                " W:" + element.getWidth() + " H:" + element.getHeight());
//      }
//
//    }
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#update(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, int)
   */
  @Override
  public void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException {
    if (newGameReq) {
      newGameReq = false;
      game.enterState(1);
    }
    if (loadGameReq) {
      loadGameReq = false;
      game.enterState(4);
    }
    if (settingsReq) {
      settingsReq = false;
      game.enterState(3);
    }
    if (closeReq) container.exit();
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.BasicGameState#getID()
   */
  @Override
  public int getID() {
    return 0;
  }

  @Override
  public void mouseReleased(int button, int x, int y) {
    if (button == GameInput.MOUSE_LEFT_BUTTON) {
      if (buttNewGame.isMouseOver()) newGameReq = true;
      if (buttLoadGame.isMouseOver()) loadGameReq = true;
      if (buttOptions.isMouseOver()) settingsReq = true;
      if (buttExit.isMouseOver()) closeReq = true;
    }
  }

  public void replayMusic() {
    menuMusic.stop();
    menuMusic.playRandom(1.0f, Settings.getMusicVol());
  }

  public static AudioPlayer getMusicPlayer() {
    return menuMusic;
  }
}
