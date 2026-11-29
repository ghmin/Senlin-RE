/*
 * SettingsMenu.java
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

import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisSlider;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import java.awt.FontFormatException;
import java.io.IOException;
import java.util.List;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.graphic.Sprite;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.gui.visui.VisUi;
import pl.isangeles.senlin.util.GConnector;
import pl.isangeles.senlin.util.Settings;
import pl.isangeles.senlin.util.Size;
import pl.isangeles.senlin.util.TConnector;

/**
 * Game settings state class.
 * The settings form is built with vis-ui (select boxes + sliders in a two
 * column table); includes the new UI font size option (uiFontSize).
 *
 * @author Isangeles
 */
public class SettingsMenu extends BasicGameState {
  private Sprite background;
  private VisTable menuRoot;

  private VisSelectBox<String> resolution;
  private VisSelectBox<String> language;
  private VisSelectBox<String> fow;
  private VisSelectBox<String> mapRender;
  private VisSelectBox<String> module;
  private VisSlider effectsVol;
  private VisSlider musicVol;
  private VisSlider fontSize;
  private VisLabel effectsVolVal;
  private VisLabel musicVolVal;
  private VisLabel fontSizeVal;
  private VisTextButton buttBack;

  /** display-name -> raw-id maps for select boxes whose items are localized */
  private final java.util.Map<String, String> langIds = new java.util.HashMap<>();
  private final java.util.Map<String, String> fowIds = new java.util.HashMap<>();
  private final java.util.Map<String, String> mRenIds = new java.util.HashMap<>();

  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    try {
      background = new Sprite(GConnector.getInput("field/mainMenuBg.png"), "menuBg", false);

      resolution = selectBox(Settings.getResList(), null, null);
      language = selectBox(Settings.getLangList(), "sValue_", langIds);
      fow = selectBox(Settings.getFowTypes(), "sValue_", fowIds);
      mapRender = selectBox(Settings.getMapRenderTypes(), "sValue_", mRenIds);
      module = selectBox(modulesList(), null, null);

      effectsVol = volumeSlider();
      musicVol = volumeSlider();
      effectsVolVal = new VisLabel();
      musicVolVal = new VisLabel();
      fontSize = new VisSlider(Settings.MIN_UI_FONT_SIZE, Settings.MAX_UI_FONT_SIZE, 1, false);
      fontSizeVal = new VisLabel();
      effectsVol.addListener(new UiAction(this::refreshVolumeLabels));
      musicVol.addListener(new UiAction(this::refreshVolumeLabels));
      fontSize.addListener(new UiAction(this::refreshVolumeLabels));

      buttBack = new VisTextButton(TConnector.getText("menu", "backName"));
      buttBack.addListener(new UiAction(this::onBackRequested));
      VisUi.register("settings.back", buttBack);

      buildForm();
      setCurrentValues();
      refreshVolumeLabels();
    } catch (GameException | IOException e) {
      e.printStackTrace();
    }
  }

  /** Builds the two-column settings form. */
  private void buildForm() {
    menuRoot = new VisTable();
    menuRoot.top();
    menuRoot.defaults().padBottom(24);

    VisTable leftCol = new VisTable();
    leftCol.defaults().left().padBottom(24);
    leftCol.add(settingRow(TConnector.getText("ui", "settRes"), resolution)).row();
    leftCol.add(settingRow(TConnector.getText("ui", "settLang"), language)).row();
    leftCol.add(settingRow(TConnector.getText("ui", "settFow"), fow)).row();
    leftCol.add(settingRow(TConnector.getText("ui", "settMRen"), mapRender)).row();
    leftCol.add(settingRow(TConnector.getText("ui", "settMod"), module)).row();

    VisTable rightCol = new VisTable();
    rightCol.defaults().left().padBottom(24);
    rightCol.add(volumeRow(TConnector.getText("ui", "settEVol"), effectsVol, effectsVolVal)).row();
    rightCol.add(volumeRow(TConnector.getText("ui", "settMVol"), musicVol, musicVolVal)).row();
    rightCol.add(volumeRow(TConnector.getText("menu", "settFontName"), fontSize, fontSizeVal))
        .row();

    menuRoot.add(new VisLabel(TConnector.getText("menu", "settName")))
        .padTop(60)
        .padBottom(40)
        .colspan(2)
        .center()
        .row();
    menuRoot.add(leftCol).padLeft(60).padRight(60).top();
    menuRoot.add(rightCol).padLeft(60).padRight(60).top().row();
    menuRoot.add(buttBack).size(160, 46).colspan(2).padTop(30).center().row();
  }

  /** Creates a labeled select box row. */
  private VisTable settingRow(String label, VisSelectBox<String> box) {
    VisTable row = new VisTable();
    row.add(new VisLabel(label)).width(110).left().padRight(12);
    row.add(box).width(180).height(36).left();
    return row;
  }

  /** Creates a labeled slider row with current value label. */
  private VisTable volumeRow(String label, VisSlider slider, VisLabel valueLabel) {
    VisTable row = new VisTable();
    row.add(new VisLabel(label)).width(110).left().padRight(12);
    row.add(slider).width(180).height(30).left().padRight(10);
    row.add(valueLabel).left();
    return row;
  }

  /**
   * Creates a select box from string values. When a lang prefix is given,
   * items show localized names and the display->id mapping is filled into
   * the passed map (so applySettings can store the raw id, never the
   * localized display text).
   */
  private VisSelectBox<String> selectBox(
      String[] values, String langPrefix, java.util.Map<String, String> idMap) {
    VisSelectBox<String> box = new VisSelectBox<>();
    Array<String> items = new Array<>();
    for (String val : values) {
      String display = langPrefix != null ? TConnector.getText("ui", langPrefix + val) : val;
      items.add(display);
      if (idMap != null) {
        idMap.put(display, val);
      }
    }
    box.setItems(items);
    return box;
  }

  /** Creates a volume slider (0-100). */
  private VisSlider volumeSlider() {
    return new VisSlider(0f, 100f, 1f, false);
  }

  /** Returns available module names as array. */
  private String[] modulesList() {
    List<String> names = Settings.getModulesNames();
    return names.toArray(new String[names.size()]);
  }

  /** Refreshes slider value labels. */
  private void refreshVolumeLabels() {
    effectsVolVal.setText(Math.round(effectsVol.getValue()) + "%");
    musicVolVal.setText(Math.round(musicVol.getValue()) + "%");
    fontSizeVal.setText(Math.round(fontSize.getValue()) + " px");
  }

  /**
   * Back button action: applies settings and returns to main menu; when the
   * resolution changed, a confirm dialog warns the user first.
   */
  private void onBackRequested() {
    String currentRes = Settings.getResolution()[0] + "x" + Settings.getResolution()[1];
    boolean resChanged = !currentRes.equals(resolution.getSelected());
    if (resChanged) {
      VisDialog dialog =
          new VisDialog(TConnector.getText("menu", "settName")) {
            @Override
            protected void result(Object object) {
              if (Boolean.TRUE.equals(object)) {
                applyAndBack();
              }
            }
          };
      dialog.text(TConnector.getText("menu", "settMessConf"));
      dialog.button(TConnector.getText("menu", "yesName"), Boolean.TRUE);
      dialog.button(TConnector.getText("menu", "noName"), Boolean.FALSE);
      dialog.show(VisUi.stage());
    } else {
      applyAndBack();
    }
  }

  /** Applies all settings, saves them and returns to main menu. */
  private void applyAndBack() {
    applySettings();
    Settings.saveSettings();
    MainMenu mm = (MainMenu) game.getState(0);
    mm.replayMusic();
    game.enterState(0);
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
    return 3;
  }

  @Override
  protected VisTable visUiRoot() {
    return menuRoot;
  }

  /** Applies settings */
  private void applySettings() {
    // select boxes show localized display names: store raw ids via the maps
    Settings.setLang(langIds.getOrDefault(language.getSelected(), language.getSelected()));
    Settings.setResolution(new Size(resolution.getSelected().replace('x', ';')));
    Settings.setFowType(fowIds.getOrDefault(fow.getSelected(), fow.getSelected()));
    Settings.setMapRenderType(mRenIds.getOrDefault(mapRender.getSelected(), mapRender.getSelected()));
    Settings.setEffectsVol(effectsVol.getValue() / 100f);
    Settings.setMusicVol(musicVol.getValue() / 100f);
    Settings.setUiFontSize(Math.round(fontSize.getValue()));
    Settings.setModuleName(module.getSelected());
  }

  /** Sets current values of game settings to settings widgets. */
  private void setCurrentValues() {
    String currentRes = Settings.getResolution()[0] + "x" + Settings.getResolution()[1];
    resolution.setSelected(currentRes);
    language.setSelected(TConnector.getText("ui", "sValue_" + Settings.getLang()));
    fow.setSelected(TConnector.getText("ui", "sValue_" + Settings.getFowType()));
    mapRender.setSelected(TConnector.getText("ui", "sValue_" + Settings.getMapRenderType()));
    module.setSelected(Settings.getModuleName());
    effectsVol.setValue(Settings.getEffectsVol() * 100);
    musicVol.setValue(Settings.getMusicVol() * 100);
    fontSize.setValue(Settings.getUiFontSize());
  }
}
