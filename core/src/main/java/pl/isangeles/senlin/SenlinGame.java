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

    // ==== WORLD REPRO: zoom / click accuracy / tile stitching ====
    java.util.function.Supplier<pl.isangeles.senlin.gui.tools.UserInterface> ui =
        () -> ((GameWorld) getState(2)).diagUi();
    at.accept(
        905,
        () -> {
          var u = ui.get();
          var gw = (GameWorld) getState(2);
          Diag.raw(
              "repro | playerPos="
                  + gw.getPlayer().getPosition()[0]
                  + ","
                  + gw.getPlayer().getPosition()[1]
                  + " camPos="
                  + u.getCamera().getPos().x
                  + ","
                  + u.getCamera().getPos().y
                  + " zoom="
                  + u.getCamera().getZoom()
                  + " camSize="
                  + u.getCamera().getSize().width
                  + "x"
                  + u.getCamera().getSize().height
                  + " mapTiles="
                  + gw.getAreaMap().getWidth()
                  + "x"
                  + gw.getAreaMap().getHeight());
        });
    // zoom OUT to 0.5 (5 steps of 0.1)
    for (int i = 0; i < 5; i++) {
      final int f = 910 + i * 2;
      at.accept(f, () -> ui.get().getCamera().unzoom(0.1f));
    }
    at.accept(
        930,
        () ->
            Diag.raw(
                "repro | after zoom-out zoom="
                    + ui.get().getCamera().getZoom()
                    + " camPos="
                    + ui.get().getCamera().getPos().x
                    + ","
                    + ui.get().getCamera().getPos().y));
    at.accept(960, () -> Diag.shot("w2-zoomout-05"));
    // click at screen (1200,500) while zoom=0.5 -> destination marker + player move
    java.util.function.BiConsumer<Integer, Integer> worldClick =
        (x, y) -> {
          com.badlogic.gdx.InputProcessor proc = Gdx.input.getInputProcessor();
          proc.mouseMoved(x, y);
          proc.touchDown(x, y, 0, 0);
          proc.touchUp(x, y, 0, 0);
          var u = ui.get();
          float camX = u.getCamera().getPos().x, camY = u.getCamera().getPos().y;
          float zoom = u.getCamera().getZoom();
          Diag.raw(
              "repro-click | screen=" + x + "," + y + " zoom=" + zoom + " cam=" + camX + "," + camY);
          Diag.raw(
              "repro-click | codeWorldX="
                  + pl.isangeles.senlin.states.Global.worldX(x)
                  + " correctWorldX="
                  + (camX + x / zoom)
                  + " | codeWorldY="
                  + pl.isangeles.senlin.states.Global.worldY(y)
                  + " correctWorldY="
                  + (camY + y / zoom));
        };
    at.accept(970, () -> worldClick.accept(1200, 500));
    at.accept(
        1035,
        () -> {
          var gw = (GameWorld) getState(2);
          Diag.raw(
              "repro | destPoint="
                  + gw.getPlayer().getDestPoint().x
                  + ","
                  + gw.getPlayer().getDestPoint().y
                  + " playerPos="
                  + gw.getPlayer().getPosition()[0]
                  + ","
                  + gw.getPlayer().getPosition()[1]);
          Diag.shot("w3-click-zoom05");
        });
    // zoom back to 1.0 and click the SAME screen point
    for (int i = 0; i < 5; i++) {
      final int f = 1040 + i * 2;
      at.accept(f, () -> ui.get().getCamera().zoom(0.1f));
    }
    at.accept(1060, () -> worldClick.accept(1200, 500));
    at.accept(
        1120,
        () -> {
          var gw = (GameWorld) getState(2);
          Diag.raw(
              "repro | destPoint="
                  + gw.getPlayer().getDestPoint().x
                  + ","
                  + gw.getPlayer().getDestPoint().y
                  + " playerPos="
                  + gw.getPlayer().getPosition()[0]
                  + ","
                  + gw.getPlayer().getPosition()[1]);
          Diag.shot("w4-click-zoom1");
        });
    // zoom out to 0.4 and position the camera so the WHOLE map is in view
    for (int i = 0; i < 6; i++) {
      final int f = 1130 + i * 2;
      at.accept(f, () -> ui.get().getCamera().unzoom(0.1f));
    }
    at.accept(
        1150,
        () -> {
          ui.get().getCamera().setPos(new pl.isangeles.senlin.util.Position(-100, -10));
          pl.isangeles.senlin.states.Global.setCamerPos(-100, -10);
        });
    at.accept(1200, () -> Diag.shot("w5-zoomout-fullmap"));
    at.accept(1240, Gdx.app::exit);
  }
}
