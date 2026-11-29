/*
 * WaitWindow.java
 *
 * Wait/rest window (hours picker + confirm) as a vis-ui window.
 *
 * The legacy version assembled a background sprite with two hand-drawn
 * buttons, an InfoField and a TextFont label, all positioned with manual
 * offsets and polled in mouseReleased(). This version builds the same
 * form as a VisWindow with a [- h:m +] picker row and a confirm button;
 * the public contract (open(rest)/close/reset/isOpenReq/setFocus/update)
 * is unchanged for UserInterface and BottomBar.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.tools;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisWindow;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.GameInput;
import pl.isangeles.senlin.engine.KeyListener;
import pl.isangeles.senlin.engine.Keys;
import pl.isangeles.senlin.engine.MouseListener;
import pl.isangeles.senlin.gui.visui.GameWindows;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.states.GameWorld;
import pl.isangeles.senlin.util.TConnector;

/**
 * Waiting window class (vis-ui implementation)
 *
 * @author Isangeles / Senlin-RE migration
 */
class WaitWindow implements UiElement, MouseListener, KeyListener {
  private final GameWorld gw;
  private final VisWindow window;
  private final VisLabel timeLabel;
  private final VisTextButton waitB;

  private int waitTimeH;
  private int waitTimeM;
  private boolean focus;
  private boolean rest;

  /**
   * Waiting window constructor
   *
   * @param gc Slick game container
   * @param gw Game world
   * @throws IOException On UI failure
   * @throws FontFormatException On font failure
   * @throws GameException On UI failure
   */
  public WaitWindow(GameContainer gc, GameWorld gw) throws GameException {
    this.gw = gw;
    window = new VisWindow(TConnector.getText("ui", "waitWinTitle"));
    window.setMovable(false);
    window.setResizable(false);
    window.defaults().pad(6);

    VisTextButton hMinusB = new VisTextButton("-");
    timeLabel = new VisLabel("0:0");
    VisTextButton hPlusB = new VisTextButton("+");

    com.kotcrab.vis.ui.widget.VisTable pickerRow = new com.kotcrab.vis.ui.widget.VisTable();
    pickerRow.add(hMinusB).size(48, 44).padRight(12);
    pickerRow.add(timeLabel).width(90).center();
    pickerRow.add(hPlusB).size(48, 44).padLeft(12);

    waitB = new VisTextButton(TConnector.getText("ui", "waitWinWait"));
    hMinusB.addListener(
        new UiAction(
            () -> {
              if (waitTimeH > 0) waitTimeH--;
              update();
            }));
    hPlusB.addListener(
        new UiAction(
            () -> {
              waitTimeH += 1;
              update();
            }));
    waitB.addListener(
        new UiAction(this::confirmWait));

    window.add(pickerRow).row();
    window.add(waitB).size(160, 46).row();
    window.pack();

    focus = true;
  }

  /** Applies the chosen wait time to the world clock (legacy behaviour). */
  private void confirmWait() {
    gw.getDay().getTime().addHours(waitTimeH);
    gw.getPlayer().modHealth(5 * waitTimeH); // restore player HP during rest
    waitTimeH = 0;
    waitTimeM = 0;
    update();
  }

  /** Legacy draw hook — the vis-ui stage renders this window (intentionally empty). */
  @Override
  public void draw(float x, float y) {}

  /**
   * Opens window
   *
   * @param rest True if character resting, false if just waiting
   */
  public void open(boolean rest) {
    this.rest = rest;
    if (rest) waitB.setText(TConnector.getText("ui", "waitWinRest"));
    else waitB.setText(TConnector.getText("ui", "waitWinWait"));
    if (window.getStage() == null) GameWindows.show(window);
    update();
  }

  @Override
  public void close() {
    GameWindows.hide(window);
    reset();
  }

  @Override
  public void update() {
    timeLabel.setText(waitTimeH + ":" + waitTimeM);
  }

  @Override
  public void reset() {
    rest = false;
    waitTimeH = 0;
    waitTimeM = 0;
    if (timeLabel != null) timeLabel.setText(waitTimeH + ":" + waitTimeM);
  }

  @Override
  public boolean isOpenReq() {
    return window.getStage() != null;
  }

  /**
   * Checks if mouse is over window (replaces the inherited MouseOverArea of
   * the legacy InterfaceObject base).
   *
   * @return True if pointer is over the window
   */
  public boolean isMouseOver() {
    return GameWindows.pointerOver(window);
  }

  /**
   * Sets or removes focus from window (kept for the legacy contract; vis-ui
   * handles focus itself).
   *
   * @param focus True to set focus, false to remove
   */
  public void setFocus(boolean focus) {
    this.focus = focus;
  }

  @Override
  public void inputEnded() {}

  @Override
  public void inputStarted() {}

  @Override
  public boolean isAcceptingInput() {
    return focus;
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
    // handled by vis-ui widgets; kept for the MouseListener contract
  }

  @Override
  public void mouseWheelMoved(int change) {}

  @Override
  public void keyPressed(int key, char c) {}

  @Override
  public void keyReleased(int key, char c) {
    if (key == Keys.ESCAPE && isOpenReq()) close();
  }
}
