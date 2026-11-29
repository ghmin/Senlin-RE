/*
 * NewGameMenu.java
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

import com.kotcrab.vis.ui.widget.VisImage;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import java.awt.FontFormatException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.ParserConfigurationException;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.Image;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import org.xml.sax.SAXException;
import pl.isangeles.senlin.core.Attribute;
import pl.isangeles.senlin.core.Attributes;
import pl.isangeles.senlin.core.Module;
import pl.isangeles.senlin.core.character.Attitude;
import pl.isangeles.senlin.core.character.Character;
import pl.isangeles.senlin.core.character.Gender;
import pl.isangeles.senlin.core.character.Race;
import pl.isangeles.senlin.data.EffectsBase;
import pl.isangeles.senlin.data.SkillsBase;
import pl.isangeles.senlin.graphic.Sprite;
import pl.isangeles.senlin.gui.Portrait;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.gui.visui.VisUi;
import pl.isangeles.senlin.util.GConnector;
import pl.isangeles.senlin.util.Settings;
import pl.isangeles.senlin.util.TConnector;

/**
 * Class for new game menu used to create new character for player.
 * The whole form (name, five attributes, gender, portrait, start/back) is
 * laid out with vis-ui tables instead of manual coordinate math; widget
 * callbacks replace the update()-flag polling.
 *
 * @author Isangeles
 */
public class NewGameMenu extends BasicGameState {
  /** Language keys of the five attributes, in display order. */
  private static final String[] ATTR_KEYS = {
    "attStrName", "attConName", "attDexName", "attIntName", "attWisName"
  };
  /** Language keys of the attribute descriptions (tooltips). */
  private static final String[] ATTR_INFO_KEYS = {
    "strInfo", "conInfo", "dexInfo", "intInfo", "wisInfo"
  };

  private Sprite background;
  private VisTable menuRoot;

  // character form model
  private final int[] attrValues = {1, 1, 1, 1, 1};
  private Attribute attrPoints;
  private VisLabel[] attrValueLabels;
  private VisLabel pointsLabel;
  private VisTextField nameField;
  private VisSelectBox<String> genderBox;

  // portraits
  private List<Portrait> portraits;
  private int imgId;
  private VisImage portraitImage;
  private VisTextButton prevPortraitB;
  private VisTextButton nextPortraitB;

  private VisTextButton nextB;
  private VisTextButton backB;

  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    try {
      Module.setDir(Settings.getModuleName());
      EffectsBase.load(Module.getSkillsPath(), container);
      SkillsBase.load(Module.getSkillsPath(), container);

      attrPoints = new Attribute(5);
      background = new Sprite(GConnector.getInput("field/mainMenuBg.png"), "menuBg", false);

      portraits = new ArrayList<>();
      List<Image> imgPorList = GConnector.getPortraits();
      for (Image img : imgPorList.toArray(new Image[imgPorList.size()])) {
        portraits.add(new Portrait(img, container));
      }

      buildForm();
    } catch (IOException | FontFormatException | SAXException | ParserConfigurationException e) {
      System.err.println(e.getMessage());
    }
  }

  /** Builds the whole character-creation form as a vis-ui table tree. */
  private void buildForm() {
    // ---- name row ----
    nameField = new VisTextField();
    nameField.setMessageText(TConnector.getText("ui", "charName"));
    nameField.setMaxLength(16);

    // ---- attributes row: 5 columns of [name / - value +] ----
    attrValueLabels = new VisLabel[ATTR_KEYS.length];
    VisTable attrRow = new VisTable();
    for (int i = 0; i < ATTR_KEYS.length; i++) {
      attrValueLabels[i] = new VisLabel(String.valueOf(attrValues[i]));
      attrRow.add(attrColumn(i)).padRight(30);
    }

    // ---- gender + points row ----
    genderBox = new VisSelectBox<>();
    genderBox.setItems(
        TConnector.getText("ui", "genMale"), TConnector.getText("ui", "genFemale"));
    pointsLabel = new VisLabel();
    VisTable subRow = new VisTable();
    subRow.add(new VisLabel(TConnector.getText("ui", "genName"))).padRight(10);
    subRow.add(genderBox).width(120).height(34).padRight(40);
    subRow.add(pointsLabel);

    // ---- portrait row ----
    portraitImage =
        new VisImage(new TextureRegionDrawable(portraits.get(imgId).getScene2dRegion()));
    prevPortraitB = new VisTextButton("<");
    nextPortraitB = new VisTextButton(">");
    prevPortraitB.addListener(
        new UiAction(
            () -> {
              if (imgId > 0) {
                imgId--;
                refreshPortrait();
              }
            }));
    nextPortraitB.addListener(
        new UiAction(
            () -> {
              if (imgId < portraits.size() - 1) {
                imgId++;
                refreshPortrait();
              }
            }));

    // ---- bottom buttons ----
    backB = new VisTextButton(TConnector.getText("menu", "backName"));
    nextB = new VisTextButton(TConnector.getText("menu", "ngName"));
    nextB.setDisabled(true);
    backB.addListener(new UiAction(() -> game.enterState(0)));
    nextB.addListener(new UiAction(this::startGame));

    nameField.addListener(new UiAction(this::refreshUi));

    VisTable bottomRow = new VisTable();
    bottomRow.add(backB).size(160, 46).padRight(40);
    bottomRow.add(nextB).size(160, 46);

    // ---- root layout (rows stacked and centered by the table) ----
    menuRoot = new VisTable();
    menuRoot.top();
    menuRoot.add(new VisLabel(TConnector.getText("ui", "charName") + ":"))
        .padTop(50)
        .padBottom(8)
        .row();
    menuRoot.add(nameField).width(300).height(44).padBottom(30).row();
    menuRoot.add(attrRow).padBottom(30).row();
    menuRoot.add(subRow).padBottom(20).row();
    VisTable porRow = new VisTable();
    porRow.add(prevPortraitB).size(46, 150).padRight(16);
    porRow.add(portraitImage).size(120, 150).padRight(16);
    porRow.add(nextPortraitB).size(46, 150);
    menuRoot.add(porRow).padBottom(40).row();
    menuRoot.add(bottomRow).row();

    VisUi.register("newgame.start", nextB);
    VisUi.register("newgame.back", backB);
    refreshUi();
  }

  /** Builds one attribute column: name label, [- value +] switch, tooltip. */
  private VisTable attrColumn(int index) {
    VisTable col = new VisTable();
    VisLabel nameLabel = new VisLabel(TConnector.getText("ui", ATTR_KEYS[index]));
    VisTextButton minusB = new VisTextButton("-");
    VisTextButton plusB = new VisTextButton("+");
    minusB.addListener(new UiAction(() -> changeAttr(index, -1)));
    plusB.addListener(new UiAction(() -> changeAttr(index, +1)));
    col.add(nameLabel).padBottom(6).row();
    VisTable switchRow = new VisTable();
    switchRow.add(minusB).size(40, 40).padRight(8);
    switchRow.add(attrValueLabels[index]).width(50).center();
    switchRow.add(plusB).size(40, 40);
    col.add(switchRow).row();
    // attribute description as tooltip
    new com.kotcrab.vis.ui.widget.Tooltip.Builder(
            TConnector.getText("ui", ATTR_INFO_KEYS[index]))
        .target(col)
        .build();
    return col;
  }

  /** Changes attribute value by +/-1, respecting the shared points pool. */
  private void changeAttr(int index, int delta) {
    if (delta > 0 && attrPoints.getValue() > 0) {
      attrValues[index]++;
      attrPoints.decrement();
    } else if (delta < 0 && attrValues[index] > 1) {
      attrValues[index]--;
      attrPoints.increment();
    }
    refreshUi();
  }

  /** Refreshes attribute values, remaining points and start button state. */
  private void refreshUi() {
    for (int i = 0; i < attrValueLabels.length; i++) {
      attrValueLabels[i].setText(String.valueOf(attrValues[i]));
    }
    pointsLabel.setText(TConnector.getText("ui", "attPtsName") + ": " + attrPoints.getValue());
    boolean ready = nameField.getText() != null && !nameField.getText().isEmpty()
        && attrPoints.getValue() == 0;
    nextB.setDisabled(!ready);
  }

  /** Shows currently selected portrait in the portrait image widget. */
  private void refreshPortrait() {
    portraitImage.setDrawable(
        new TextureRegionDrawable(portraits.get(imgId).getScene2dRegion()));
  }

  /** Creates the player character and enters the game world (loading screen first). */
  public void startGame() {
    try {
      game.addState(new LoadingScreen(createPlayer(container)));
      game.getState(4).init(container, game);
      game.enterState(4);
    } catch (IOException | FontFormatException | GameException e) {
      e.printStackTrace();
      System.exit(1);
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
    return 1;
  }

  @Override
  protected VisTable visUiRoot() {
    return menuRoot;
  }

  /**
   * Creates player character.
   *
   * @param gc Game container
   * @return New player character
   * @throws GameException On character creation failure
   * @throws IOException On data load failure
   * @throws FontFormatException On font load failure
   */
  public Character createPlayer(GameContainer gc)
      throws GameException, IOException, FontFormatException {
    String name = nameField.getText();
    Gender gender = genderBox.getSelectedIndex() == 1 ? Gender.FEMALE : Gender.MALE;
    Portrait portrait = portraits.get(imgId);
    Attributes attributes =
        new Attributes(
            attrValues[0], attrValues[1], attrValues[2], attrValues[3], attrValues[4]);
    return new Character(
        "player",
        gender,
        Race.HUMAN,
        Attitude.FRIENDLY,
        "",
        name,
        1,
        attributes,
        portrait,
        gender.getSSName("cloth-1222211-80x90.png"),
        false,
        gc);
  }

  /**
   * Autopilot helper (diagnostics only): fills the form with a valid test
   * character so the game world can be reached without real input.
   */
  public void diagAutofill() {
    nameField.setText("Test");
    for (int i = 0; i < attrValues.length; i++) {
      if (attrPoints.getValue() > 0) {
        attrValues[i]++;
        attrPoints.decrement();
      }
    }
    refreshUi();
  }
}
