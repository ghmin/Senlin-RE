/*
 * GameInput.java
 *
 * Input facade replacing org.newdawn.slick.Input and the Slick container
 * listener dispatching. Implemented as the single libGDX InputProcessor;
 * mouse coordinates are converted from window space to game design space.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import java.util.ArrayList;
import java.util.List;

/**
 * Central input hub: polls keyboard/mouse state (Slick-style API) and
 * dispatches events to registered {@link MouseListener}s and
 * {@link KeyListener}s.
 */
public class GameInput implements com.badlogic.gdx.InputProcessor {
  /** Left mouse button index, mirrors Slick2D. */
  public static final int MOUSE_LEFT_BUTTON = 0;
  /** Right mouse button index, mirrors Slick2D. */
  public static final int MOUSE_RIGHT_BUTTON = 1;

  private final List<MouseListener> mouseListeners = new ArrayList<>();
  private final List<KeyListener> keyListeners = new ArrayList<>();
  private final int designWidth;
  private final int designHeight;

  private int mouseX;
  private int mouseY;
  private int pressX;
  private int pressY;
  private TextField activeTextField;

  /**
   * Creates input hub for given design resolution.
   *
   * @param designWidth Design resolution width
   * @param designHeight Design resolution height
   */
  public GameInput(int designWidth, int designHeight) {
    this.designWidth = designWidth;
    this.designHeight = designHeight;
    mouseX = designWidth / 2;
    mouseY = designHeight / 2;
  }

  /**
   * Returns mouse position on x axis (design resolution coordinates).
   *
   * @return Mouse x
   */
  public int getMouseX() {
    return mouseX;
  }

  /**
   * Returns mouse position on y axis (design resolution coordinates).
   *
   * @return Mouse y
   */
  public int getMouseY() {
    return mouseY;
  }

  /**
   * Returns true if given key is currently pressed.
   *
   * @param key Key code (see Keys)
   * @return True if key is down
   */
  public boolean isKeyDown(int key) {
    return Gdx.input.isKeyPressed(key);
  }

  /**
   * Returns true if given mouse button is currently pressed.
   *
   * @param button Button index
   * @return True if button is down
   */
  public boolean isMouseButtonDown(int button) {
    return Gdx.input.isButtonPressed(button);
  }

  /**
   * Registers mouse listener.
   *
   * @param listener Listener to register
   */
  public void addMouseListener(MouseListener listener) {
    if (!mouseListeners.contains(listener)) {
      mouseListeners.add(listener);
      listener.setInput(this);
    }
  }

  /**
   * Registers key listener.
   *
   * @param listener Listener to register
   */
  public void addKeyListener(KeyListener listener) {
    if (!keyListeners.contains(listener)) {
      keyListeners.add(listener);
      listener.setInput(this);
    }
  }

  /**
   * Sets text field receiving typed characters.
   *
   * @param textField Text field or null
   */
  public void setActiveTextField(TextField textField) {
    this.activeTextField = textField;
  }

  /**
   * Returns text field currently receiving input.
   *
   * @return Active text field or null
   */
  public TextField getActiveTextField() {
    return activeTextField;
  }

  // ------------------------------------------------------------------
  // libGDX InputProcessor implementation
  // ------------------------------------------------------------------

  @Override
  public boolean keyDown(int keycode) {
    if (activeTextField != null && activeTextField.hasFocus()) {
      activeTextField.keyPressed(keycode);
    }
    for (KeyListener listener : keyListeners) {
      if (listener.isAcceptingInput()) {
        listener.keyPressed(keycode, '\0');
      }
    }
    return true;
  }

  @Override
  public boolean keyUp(int keycode) {
    for (KeyListener listener : keyListeners) {
      if (listener.isAcceptingInput()) {
        listener.keyReleased(keycode, '\0');
      }
    }
    return true;
  }

  @Override
  public boolean keyTyped(char character) {
    if (activeTextField != null && activeTextField.hasFocus()) {
      activeTextField.typeCharacter(character);
    }
    return true;
  }

  @Override
  public boolean touchDown(int screenX, int screenY, int pointer, int button) {
    updateMouse(screenX, screenY);
    pressX = mouseX;
    pressY = mouseY;
    for (MouseListener listener : mouseListeners) {
      if (listener.isAcceptingInput()) {
        listener.mousePressed(button, mouseX, mouseY);
      }
    }
    return true;
  }

  @Override
  public boolean touchUp(int screenX, int screenY, int pointer, int button) {
    updateMouse(screenX, screenY);
    for (MouseListener listener : mouseListeners) {
      if (listener.isAcceptingInput()) {
        listener.mouseReleased(button, mouseX, mouseY);
        if (Math.abs(mouseX - pressX) < 5 && Math.abs(mouseY - pressY) < 5) {
          listener.mouseClicked(button, mouseX, mouseY, 1);
        }
      }
    }
    return true;
  }

  @Override
  public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
    return true;
  }

  @Override
  public boolean touchDragged(int screenX, int screenY, int pointer) {
    int oldX = mouseX;
    int oldY = mouseY;
    updateMouse(screenX, screenY);
    for (MouseListener listener : mouseListeners) {
      if (listener.isAcceptingInput()) {
        listener.mouseDragged(oldX, oldY, mouseX, mouseY);
      }
    }
    return true;
  }

  @Override
  public boolean mouseMoved(int screenX, int screenY) {
    int oldX = mouseX;
    int oldY = mouseY;
    updateMouse(screenX, screenY);
    for (MouseListener listener : mouseListeners) {
      if (listener.isAcceptingInput()) {
        listener.mouseMoved(oldX, oldY, mouseX, mouseY);
      }
    }
    return true;
  }

  @Override
  public boolean scrolled(float amountX, float amountY) {
    int change = -Math.round(amountY);
    for (MouseListener listener : mouseListeners) {
      if (listener.isAcceptingInput()) {
        listener.mouseWheelMoved(change);
      }
    }
    return true;
  }

  /**
   * Converts window coordinates to design resolution coordinates.
   *
   * @param screenX Window x
   * @param screenY Window y
   */
  private void updateMouse(int screenX, int screenY) {
    mouseX = Math.round(screenX * (float) designWidth / Math.max(1, Gdx.graphics.getWidth()));
    mouseY = Math.round(screenY * (float) designHeight / Math.max(1, Gdx.graphics.getHeight()));
  }
}
