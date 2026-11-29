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
import pl.isangeles.senlin.gui.*;
import pl.isangeles.senlin.util.Coords;
import pl.isangeles.senlin.util.GConnector;
import pl.isangeles.senlin.util.Settings;
import pl.isangeles.senlin.util.TConnector;

/**
 * Class for new game menu used to create new character for player
 *
 * @author Isangeles
 */
public class NewGameMenu extends BasicGameState {
  private Sprite background;
  private Switch strS;
  private Switch conS;
  private Switch dexS;
  private Switch intS;
  private Switch wisS;
  private TextSwitch genS;
  private PointsField attrPointsF;
  private Attribute attrPoints;

  private TextInput nameI;

  private List<Portrait> portraits;
  private int imgId;
  private Button nextPortraitB;
  private Button prevPortraitB;

  // private Character player;

  private Button nextB;
  private Button backB;

  private boolean mainMenuReq;
  private boolean gameWorldReq;
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#init(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame)
   */
  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    try {
      Module.setDir(Settings.getModuleName());
      EffectsBase.load(Module.getSkillsPath(), container);
      SkillsBase.load(Module.getSkillsPath(), container);

      attrPoints = new Attribute(5);

      background = new Sprite(GConnector.getInput("field/mainMenuBg.png"), "menuBg", false);
      // attribute labels come from the language pack (hardcoded english names
      // prevented full localization)
      strS =
          new Switch(
              container,
              TConnector.getText("ui", "attStrName"),
              1,
              attrPoints,
              TConnector.getText("ui", "strInfo"));
      conS =
          new Switch(
              container,
              TConnector.getText("ui", "attConName"),
              1,
              attrPoints,
              TConnector.getText("ui", "conInfo"));
      dexS =
          new Switch(
              container,
              TConnector.getText("ui", "attDexName"),
              1,
              attrPoints,
              TConnector.getText("ui", "dexInfo"));
      intS =
          new Switch(
              container,
              TConnector.getText("ui", "attIntName"),
              1,
              attrPoints,
              TConnector.getText("ui", "intInfo"));
      wisS =
          new Switch(
              container,
              TConnector.getText("ui", "attWisName"),
              1,
              attrPoints,
              TConnector.getText("ui", "wisInfo"));
      genS =
          new TextSwitch(
              container,
              TConnector.getText("ui", "genName"),
              new String[] {
                TConnector.getText("ui", "genMale"), TConnector.getText("ui", "genFemale")
              });
      attrPointsF =
          new PointsField(
              GConnector.getInput("field/ptsFieldBG.png"),
              "fieldAP",
              false,
              attrPoints,
              TConnector.getText("ui", "attPtsName"),
              container,
              TConnector.getText("ui", "attPtsInfo"));

      portraits = new ArrayList<>();
      List<Image> imgPorList = GConnector.getPortraits();
      for (Image img : imgPorList.toArray(new Image[imgPorList.size()])) {
        portraits.add(new Portrait(img, container));
      }

      nextPortraitB =
          new Button(GConnector.getInput("button/buttonNext.png"), "buttNP", false, "", container);
      prevPortraitB =
          new Button(GConnector.getInput("button/buttonBack.png"), "buttBP", false, "", container);

      nameI =
          new TextInput(
              GConnector.getInput("field/textFieldBG.png"), "fieldName", false, container);

      nextB =
          new Button(GConnector.getInput("button/buttonNext.png"), "buttN", false, "", container);
      backB =
          new Button(GConnector.getInput("button/buttonBack.png"), "buttB", false, "", container);

      nextB.setActive(false);
    } catch (IOException | FontFormatException | SAXException | ParserConfigurationException e) {
      System.err.println(e.getMessage());
    }
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#render(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, org.newdawn.slick.Painter)
   */
  @Override
  public void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException {
    background.drawFullScreen();
    // Layout: all positions are WINDOW pixels (scaledPos=false), derived from
    // Coords anchors so the scene stays centered at any resolution.
    // name input: top center
    float nameX = Coords.getX("CE", 0) - nameI.getScaledWidth() / 2;
    nameI.draw(nameX, Coords.getY("TL", 80), false);
    nameI.render(g);
    // five attribute switches: one centered row, equal gaps
    float barW = strS.getScaledWidth();
    float gap = Coords.getDis(40);
    float rowW = barW * 5 + gap * 4;
    float barX = (container.getWidth() - rowW) / 2;
    float barY = Coords.getY("TL", 220);
    strS.draw(barX, barY, false);
    conS.draw(barX + (barW + gap), barY, false);
    dexS.draw(barX + (barW + gap) * 2, barY, false);
    intS.draw(barX + (barW + gap) * 3, barY, false);
    wisS.draw(barX + (barW + gap) * 4, barY, false);
    // points field (right end) and gender switch (left end) below the row
    float subY = barY + strS.getScaledHeight() + Coords.getDis(60);
    attrPointsF.draw(barX + rowW - attrPointsF.getScaledWidth(), subY, false);
    genS.draw(barX, subY, false);
    // portrait preview centered under the gender switch, flip buttons aside
    float porW = Coords.getSize(120f); // window px
    float porH = Coords.getSize(150f); // window px
    float porX = barX + (barW - porW) / 2;
    float porY = subY + genS.getScaledHeight() + Coords.getDis(80);
    // size passed in design px (the 5-arg variant scales size back to window px);
    // scaledPos=false keeps the position in window px too
    portraits.get(imgId).draw(
        porX, porY, porW / Coords.getScale(), porH / Coords.getScale(), false);
    prevPortraitB.draw(
        porX - prevPortraitB.getScaledWidth() - Coords.getDis(15),
        porY + porH / 2 - prevPortraitB.getScaledHeight() / 2,
        false);
    nextPortraitB.draw(
        porX + porW + Coords.getDis(15),
        porY + porH / 2 - nextPortraitB.getScaledHeight() / 2,
        false);
    // bottom corners, fully inside the window
    nextB.draw(Coords.getX("BR", 80), Coords.getY("BR", 100), false);
    backB.draw(Coords.getX("BL", 80), Coords.getY("BL", 100), false);
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#update(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, int)
   */
  @Override
  public void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException {
    if (mainMenuReq) {
      mainMenuReq = false;
      game.enterState(0);
    }
    if (gameWorldReq) {
      gameWorldReq = false;
      try {
        game.addState(new LoadingScreen(createPlayer(container)));
      } catch (IOException | FontFormatException e) {
        e.printStackTrace();
        System.exit(1);
      }
      game.getState(4).init(container, game);
      game.enterState(4);
    }

    if (nameI.getText() != null && attrPoints.getValue() == 0) nextB.setActive(true);
    else nextB.setActive(false);
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.BasicGameState#getID()
   */
  @Override
  public int getID() {
    return 1;
  }

  @Override
  public void mouseReleased(int button, int x, int y) {
    if (nextPortraitB.isMouseOver() && imgId < portraits.size() - 1) imgId++;
    else if (prevPortraitB.isMouseOver() && imgId > 0) imgId--;

    if (nextB.isMouseOver() && nextB.isActive()) {
      gameWorldReq = true;
    }

    if (backB.isMouseOver()) mainMenuReq = true;
  }
  /**
   * Creates player character
   *
   * @param gc
   * @return
   * @throws GameException
   * @throws IOException
   * @throws FontFormatException
   */
  private Character createPlayer(GameContainer gc)
      throws GameException, IOException, FontFormatException {
    String name = nameI.getText();
    Gender gender;
    switch (genS.getValueId()) {
      case 0:
        gender = Gender.MALE;
        break;
      case 1:
        gender = Gender.FEMALE;
        break;
      default:
        gender = Gender.MALE;
    }
    Portrait portrait = portraits.get(imgId);
    Attributes attributes =
        new Attributes(
            strS.getValue(), conS.getValue(), dexS.getValue(), intS.getValue(), wisS.getValue());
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
}
