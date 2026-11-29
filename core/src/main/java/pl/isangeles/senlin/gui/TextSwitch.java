/*
 * TextSwitch.java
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
package pl.isangeles.senlin.gui;
import pl.isangeles.senlin.util.Settings;

import pl.isangeles.senlin.engine.GameFont;
import java.awt.FontFormatException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameInput;
import pl.isangeles.senlin.engine.Keys;
import pl.isangeles.senlin.engine.MouseListener;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.TextFont;
import pl.isangeles.senlin.data.GBase;
import pl.isangeles.senlin.util.GConnector;

/**
 * Switch for manipulation of text values
 *
 * @author Isangeles
 */
public final class TextSwitch extends InterfaceObject implements MouseListener {
  private String label;
  private List<String> values = new ArrayList<>();
  private int currentValueId;
  private TextFont ttf;
  private Button plus;
  private Button minus;
  private boolean isChange;
  /**
   * Text switch constructor
   *
   * @param gc Slick game container
   * @param textToSwitch String with all text values to switch
   * @throws GameException
   * @throws FontFormatException
   * @throws IOException
   */
  public TextSwitch(GameContainer gc, String label, String[] textToSwitch)
      throws GameException, FontFormatException, IOException {
    super(GConnector.getInput("switch/switchBG.png"), "switchBG", false, gc);

    plus = new Button(GBase.getImage("buttonNext"), "", gc);
    minus = new Button(GBase.getImage("buttonBack"), "", gc);
    gc.getInput().addMouseListener(this);

    File fontFile = pl.isangeles.senlin.util.Fs.internal("font" + File.separator + "SIMSUN.ttf");
    GameFont textFont = GameFont.createFont(GameFont.TRUETYPE_FONT, fontFile);
    ttf = new TextFont(textFont.deriveFont(12f * Settings.getUiFontScale()), true);

    this.label = label;
    for (String text : textToSwitch) {
      values.add(text);
    }
  }
  /**
   * Text switch constructor(with info window)
   *
   * @param gc Slick game container
   * @param textToSwitch textToSwitch String with all text values to switch
   * @param info Text for info
   * @throws GameException
   * @throws FontFormatException
   * @throws IOException
   */
  public TextSwitch(GameContainer gc, String label, String[] textToSwitch, String info)
      throws GameException, FontFormatException, IOException {
    super(GConnector.getInput("switch/switchBG.png"), "switchBG", false, gc, info);

    plus =
        new Button(GConnector.getInput("switch/switchButtonPlus.png"), "switchTBP", false, "", gc);
    minus =
        new Button(GConnector.getInput("switch/switchButtonMinus.png"), "switchTBM", false, "", gc);
    gc.getInput().addMouseListener(this);

    File fontFile = pl.isangeles.senlin.util.Fs.internal("font" + File.separator + "SIMSUN.ttf");
    GameFont textFont = GameFont.createFont(GameFont.TRUETYPE_FONT, fontFile);
    ttf = new TextFont(textFont.deriveFont(12f * Settings.getUiFontScale()), true);

    this.label = label;
    for (String text : textToSwitch) {
      values.add(text);
    }
  }
  /** Draws switch */
  @Override
  public void draw(float x, float y, boolean scaledPos) {
    super.draw(x, y, scaledPos);

    // offsets must be expressed in the same space as (x, y), see Switch.draw
    float barW = scaledPos ? getWidth() : getScaledWidth();
    float buttW = scaledPos ? plus.getWidth() : plus.getScaledWidth();
    float topGap = scaledPos ? 2f : getDis(2);
    plus.draw(x + barW - buttW, y + topGap, scaledPos);
    minus.draw(x, y + topGap, scaledPos);

    ttf.drawString(getCenter(scaledPos).x, getBR(scaledPos).y, label);
    super.drawString(values.get(currentValueId), ttf, scaledPos);
  }
  /**
   * Returns current switch value
   *
   * @return String with actual switch value
   */
  public String getString() {
    return values.get(currentValueId);
  }
  /**
   * Returns current value ID
   *
   * @return Numerical ID
   */
  public int getValueId() {
    return currentValueId;
  }
  /**
   * Returns list with switch values
   *
   * @return List with values
   */
  public List<String> getValues() {
    return values;
  }
  /**
   * Set value with specified ID as current value
   *
   * @param valueId Value ID
   * @return True if value was selected, false if specified ID was incorrect
   */
  public boolean setValue(int valueId) {
    if (valueId > 0 && valueId < values.size()) {
      this.currentValueId = valueId;
      return true;
    } else return false;
  }
  /**
   * Set value as current value
   *
   * @param valueId Value
   * @return True if value was selected, false if specified value was incorrect
   */
  public boolean setValue(String value) {
    for (int i = 0; i < values.size(); i++) {
      if (value.equals(values.get(i))) {
        currentValueId = i;
        return true;
      }
    }
    return false;
  }
  /**
   * Checks if switch value been changed
   *
   * @return True if value was changed, false otherwise
   */
  public boolean isChange() {
    return isChange;
  }

  @Override
  public void inputEnded() {}

  @Override
  public void inputStarted() {}

  @Override
  public boolean isAcceptingInput() {
    return true;
  }

  @Override
  public void setInput(GameInput input) {}

  @Override
  public void mouseClicked(int button, int x, int y, int clickCount) {}

  @Override
  public void mouseDragged(int oldx, int oldy, int newx, int newy) {}

  @Override
  public void mouseMoved(int oldx, int oldy, int newx, int newy) {}

  @Override
  public void mousePressed(int button, int x, int y) {}

  @Override
  public void mouseReleased(int button, int x, int y) {
    if (button == GameInput.MOUSE_LEFT_BUTTON
        && plus.isMouseOver()
        && currentValueId < values.size() - 1) {
      isChange = true;
      currentValueId++;
    } else if (button == GameInput.MOUSE_LEFT_BUTTON && minus.isMouseOver() && currentValueId > 0) {
      isChange = true;
      currentValueId--;
    }
  }

  @Override
  public void mouseWheelMoved(int change) {}
}
