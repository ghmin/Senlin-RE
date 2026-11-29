/*
 * TextInput.java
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
import java.io.IOException;
import java.io.InputStream;
import pl.isangeles.senlin.engine.Color;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameInput;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.Keys;
import pl.isangeles.senlin.engine.KeyListener;
import pl.isangeles.senlin.engine.MouseListener;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.TextFont;
import pl.isangeles.senlin.engine.AbstractComponent;
import pl.isangeles.senlin.engine.ComponentListener;
import pl.isangeles.senlin.engine.MouseOverArea;
import pl.isangeles.senlin.engine.TextField;
import pl.isangeles.senlin.data.GBase;
import pl.isangeles.senlin.util.Coords;

/**
 * Class for text fields
 *
 * @author Isangeles
 */
public class TextInput extends InterfaceObject
    implements MouseListener, KeyListener, ComponentListener {
  protected TextFont textTtf;
  protected TextField textField;
  private MouseOverArea fieldMOA;
  private GameContainer gc;
  private float width;
  private float height;
  /**
   * TextInput constructor
   *
   * @param inputToBG IntputStream to background image
   * @param ref Name for bg image on system
   * @param flipped If bg image should be flipped
   * @param gc Slick game container
   * @throws GameException
   * @throws FontFormatException
   * @throws IOException
   */
  public TextInput(InputStream inputToBG, String ref, boolean flipped, GameContainer gc)
      throws GameException, FontFormatException, IOException {
    super(inputToBG, ref, flipped, gc);
    this.gc = gc;
    this.gc.getInput().addMouseListener(this);
    this.gc.getInput().addKeyListener(this);
    width = super.getScaledWidth();
    height = super.getScaledHeight();

    GameFont font = GBase.getFont("mainUiFont");
    textTtf = new TextFont(font.deriveFont(getSize(12f) * Settings.getUiFontScale()), true);

    textField =
        new TextField(
            gc,
            textTtf,
            (int) Coords.getX("BR", 0),
            (int) Coords.getY("BR", 0),
            (int) width,
            (int) height,
            this);
    fieldMOA = new MouseOverArea(this.gc, this, 0, 0);
  }
  /**
   * TextInput constructor (with custom size)
   *
   * @param inputToBG IntputStream to background image
   * @param ref Name for bg image on system
   * @param flipped If bg image should be flipped
   * @param width Width for field
   * @param height Height for field
   * @param gc Slick game container
   * @throws GameException
   * @throws FontFormatException
   * @throws IOException
   */
  public TextInput(
      InputStream inputToBG,
      String ref,
      boolean flipped,
      float width,
      float height,
      GameContainer gc)
      throws GameException, IOException, FontFormatException {
    super(inputToBG, ref, flipped, gc);
    this.gc = gc;
    this.gc.getInput().addMouseListener(this);
    this.gc.getInput().addKeyListener(this);
    this.width = width;
    this.height = height;

    GameFont font = GBase.getFont("mainUiFont");
    textTtf = new TextFont(font.deriveFont(12f * Settings.getUiFontScale()), true);

    textField =
        new TextField(
            gc,
            textTtf,
            (int) Coords.getX("BR", 0),
            (int) Coords.getY("BR", 0),
            (int) width,
            (int) height,
            this);
    fieldMOA = new MouseOverArea(this.gc, this, 0, 0);
  }

  public void draw(float x, float y, boolean scaledPos) {
    super.draw(x, y, width, height, scaledPos);
    if (scaledPos) {
      textField.setLocation((int) (x * getScale()), (int) (y * getScale()));
      fieldMOA.setLocation(x * getScale(), y * getScale());
    } else {
      textField.setLocation((int) (x), (int) (y));
      fieldMOA.setLocation(x, y);
    }
  }
  /**
   * Renders text field
   *
   * @param g Painter
   */
  public void render(Painter g) {
    textField.render(gc, g);
  }
  /**
   * Returns current text in text field
   *
   * @return String with text from text field
   */
  public String getText() {
    return textField.getText();
  }
  /** Clears text input */
  public void clear() {
    textField.setText("");
  }
  /**
   * Toggles field border
   *
   * @param border True to enable border, false to disable
   */
  public void showBorder(boolean border) {
    if (!border) textField.setBorderColor(null);
    else textField.setBorderColor(Color.white);
  }
  /**
   * Puts specified text into text field
   *
   * @param text Text to set
   */
  public void setText(String text) {
    textField.setText(text);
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
    if (fieldMOA.isMouseOver() && textField.hasFocus()) textField.setFocus(true);
    else if (fieldMOA.isMouseOver() && !textField.hasFocus()) textField.setFocus(false);
  }

  @Override
  public void mouseWheelMoved(int change) {}

  @Override
  public void keyPressed(int key, char c) {}

  @Override
  public void keyReleased(int key, char c) {}

  @Override
  public void componentActivated(AbstractComponent source) {}
}
