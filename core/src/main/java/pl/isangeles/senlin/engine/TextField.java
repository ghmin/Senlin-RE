/*
 * TextField.java
 *
 * One-line text field, replaces org.newdawn.slick.gui.TextField.
 * Custom implementation on libGDX: keyboard input comes from GameInput
 * (key events are forwarded to the focused field), rendering is done
 * with a TextFont over the SpriteBatch.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Single-line text input field (custom libGDX implementation). */
public class TextField extends AbstractComponent {
  private final TextFont textFont;
  private float x;
  private float y;
  private float width;
  private float height;
  private String text = "";
  private boolean focused;
  private boolean active = true;
  private boolean border = true;
  private int maxLength = 40;

  /**
   * Creates text field.
   *
   * @param container Game container
   * @param font Text font for field content
   * @param x Position on x axis
   * @param y Position on y axis
   * @param width Field width
   * @param height Field height
   * @param listener Component listener (activation callback)
   */
  public TextField(
      GameContainer container,
      TextFont font,
      int x,
      int y,
      int width,
      int height,
      ComponentListener listener) {
    super(container);
    this.textFont = font;
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
    if (listener != null) {
      addListener(listener);
    }
  }

  /**
   * Moves field to given position.
   *
   * @param x Position on x axis
   * @param y Position on y axis
   */
  public void setLocation(float x, float y) {
    this.x = x;
    this.y = y;
  }

  /**
   * Renders field background, text and cursor.
   *
   * @param container Game container
   * @param painter Painter for drawing
   */
  public void render(GameContainer container, Painter painter) {
    if (!active) {
      return;
    }
    painter.ensureBatchPublic();
    // field background
    painter.drawSolidRect(x, y, width, height, new Color(73, 73, 73, 160));
    if (border) {
      painter.drawRect(x, y, width, height, Color.black);
    }
    // text with simple horizontal scroll (cursor always visible)
    String visible = text;
    float textWidth = textFont.getWidth(text);
    if (textWidth > width - 10) {
      while (visible.length() > 1 && textFont.getWidth(visible) > width - 10) {
        visible = visible.substring(1);
      }
    }
    textFont.drawString(x + 5, y + (height - textFont.getHeight()) / 2f, visible, Color.white);
    if (focused) {
      // blinking cursor (cycle of ~1s)
      long time = System.currentTimeMillis() % 1000;
      if (time < 500) {
        float cursorX = x + 5 + textFont.getWidth(visible);
        painter.drawSolidRect(cursorX, y + 4, 1f, height - 8, Color.white);
      }
    }
  }

  /**
   * Returns field content.
   *
   * @return Field text
   */
  public String getText() {
    return text;
  }

  /**
   * Replaces field content.
   *
   * @param text New text
   */
  public void setText(String text) {
    this.text = text != null ? text : "";
  }

  /**
   * Appends character to field content.
   *
   * @param character Character to append
   */
  public void typeCharacter(char character) {
    if (!focused || character < 32) {
      return;
    }
    if (text.length() < maxLength) {
      text += character;
    }
  }

  /**
   * Handles special key press (backspace, ENTER, arrows).
   *
   * @param keycode libGDX key code
   */
  public void keyPressed(int keycode) {
    if (!focused) {
      return;
    }
    if (keycode == com.badlogic.gdx.Input.Keys.BACKSPACE && !text.isEmpty()) {
      text = text.substring(0, text.length() - 1);
    } else if (keycode == com.badlogic.gdx.Input.Keys.ENTER
        || keycode == com.badlogic.gdx.Input.Keys.NUMPAD_ENTER) {
      notifyActivated();
    }
  }

  /**
   * Returns field height.
   *
   * @return Field height
   */
  public float getHeight() {
    return height;
  }

  /**
   * Returns field width.
   *
   * @return Field width
   */
  public float getWidth() {
    return width;
  }

  /**
   * Returns field focus state.
   *
   * @return True if field has focus
   */
  public boolean hasFocus() {
    return focused;
  }

  /**
   * Sets field focus state.
   *
   * @param focused True to focus field
   */
  public void setFocus(boolean focused) {
    this.focused = focused;
    GameInput input = getContainer().getInput();
    if (focused) {
      input.setActiveTextField(this);
    } else if (input.getActiveTextField() == this) {
      input.setActiveTextField(null);
    }
  }

  /**
   * Activates or deactivates field.
   *
   * @param active True to activate
   */
  public void setActive(boolean active) {
    this.active = active;
    if (!active) {
      setFocus(false);
    }
  }

  /** Deactivates field (input disabled). */
  public void deactivate() {
    setActive(false);
  }

  /**
   * Enables or disables field border (null disables).
   *
   * @param border Border color or null
   */
  public void setBorderColor(Color border) {
    this.border = border != null;
  }

  /**
   * Sets max text length.
   *
   * @param maxLength Maximum characters
   */
  public void setMaxLength(int maxLength) {
    this.maxLength = maxLength;
  }
}
