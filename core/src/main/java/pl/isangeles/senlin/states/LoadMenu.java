/*
 * LoadMenu.java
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

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.data.save.SaveEngine;
import pl.isangeles.senlin.graphic.Sprite;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.gui.visui.VisUi;
import pl.isangeles.senlin.util.GConnector;
import pl.isangeles.senlin.util.TConnector;

/**
 * Load game menu. The save list is a scrollable vis-ui table (one button per
 * save), replacing the fixed ten-slot coordinate layout.
 *
 * @author Isangeles
 */
public class LoadMenu extends BasicGameState {
  private Sprite background;
  private VisTable menuRoot;
  private VisTable savesList;
  private VisTextButton backB;
  private VisTextButton loadB;
  private File selSave;
  private final List<File> saves = new ArrayList<>();
  private final List<VisTextButton> saveButtons = new ArrayList<>();

  public LoadMenu() {}

  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    try {
      background = new Sprite(GConnector.getInput("field/mainMenuBg.png"), "menuBg", false);

      backB = new VisTextButton(TConnector.getText("menu", "backName"));
      loadB = new VisTextButton(TConnector.getText("menu", "loadName"));
      loadB.setDisabled(true);
      backB.addListener(new UiAction(() -> game.enterState(0)));
      loadB.addListener(new UiAction(this::loadSelected));
      VisUi.register("load.back", backB);
      VisUi.register("load.load", loadB);

      savesList = new VisTable();
      savesList.defaults().left().padBottom(6);
      buildSavesList();

      VisScrollPane scrollPane = new VisScrollPane(savesList);
      scrollPane.setFadeScrollBars(false);

      menuRoot = new VisTable();
      menuRoot.top().left();
      menuRoot.add(new VisLabel(TConnector.getText("menu", "lgName")))
          .padTop(50)
          .padLeft(40)
          .left()
          .row();
      menuRoot.add(scrollPane)
          .size(600, 620)
          .padLeft(40)
          .padTop(20)
          .padBottom(20)
          .row();
      VisTable bottomRow = new VisTable();
      bottomRow.add(backB).size(160, 46).padRight(40);
      bottomRow.add(loadB).size(160, 46);
      menuRoot.add(bottomRow).padLeft(40).left().row();
    } catch (Exception e) {
      e.printStackTrace();
    }

    loadSaves();
  }

  /** Fills the scrollable list with one button per save file. */
  private void buildSavesList() {
    File savesDir = new File(SaveEngine.SAVES_PATH);
    if (!savesDir.exists()) {
      savesDir.mkdirs();
    }
    File[] files = savesDir.listFiles();
    if (files == null) {
      return;
    }
    for (File save : files) {
      if (save.getName().endsWith(".ssg")) {
        saves.add(save);
        VisTextButton slot =
            new VisTextButton(save.getName().replaceAll("[.]ssg$", ""));
        slot.addListener(new UiAction(() -> selectSave(save)));
        savesList.add(slot).width(560).height(40).row();
        saveButtons.add(slot);
      }
    }
    if (saves.isEmpty()) {
      savesList.add(new VisLabel(TConnector.getText("menu", "loadEmptyName"))).left().row();
    }
  }

  /** Loads save files list (kept for save-dir creation side effect). */
  private void loadSaves() {
    File savesDir = new File(SaveEngine.SAVES_PATH);
    if (!savesDir.exists()) {
      savesDir.mkdirs();
    }
  }

  /** Marks given save as selected (exclusive checked state). */
  private void selectSave(File save) {
    selSave = save;
    for (VisTextButton button : saveButtons) {
      button.setChecked(button.getText().equals(save.getName().replaceAll("[.]ssg$", "")));
    }
    loadB.setDisabled(false);
  }

  /** Starts loading screen for the selected save. */
  private void loadSelected() {
    if (selSave == null) {
      return;
    }
    try {
      game.addState(new LoadingScreen(selSave.getName().replaceAll("[.]ssg$", "")));
      game.getState(4).init(container, game);
      game.enterState(4);
    } catch (GameException e) {
      e.printStackTrace();
    }
  }

  @Override
  public void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException {
    background.drawFullScreen();
  }

  @Override
  public void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException {}

  @Override
  public int getID() {
    // own state id: 4 is LoadingScreen's id (they previously collided, which
    // broke the 读取游戏 button after starting any game once)
    return 7;
  }

  @Override
  protected VisTable visUiRoot() {
    return menuRoot;
  }
}
