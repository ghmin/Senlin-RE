/*
 * InGameMenu.java
 *
 * In-game menu (resume/save/load/settings/exit) as a vis-ui window.
 *
 * The legacy version laid out five hand-drawn buttons with manual
 * coordinate math (x + getDis(30), y + getDis(80), ...) and polled clicks
 * in mouseReleased(). This version builds the same menu as a VisWindow
 * with VisTextButtons and a VisDialog exit confirmation; the public
 * contract (open/close/isOpenReq/isResumeReq/isSaveReq/isLoadReq/
 * isSettingsReq/isExitReq/...) is unchanged, so UserInterface, BottomBar
 * and GameWorld keep working without modification.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.tools;

import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisWindow;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.GameInput;
import pl.isangeles.senlin.engine.MouseListener;
import pl.isangeles.senlin.gui.visui.GameWindows;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.gui.visui.VisUi;
import pl.isangeles.senlin.util.TConnector;

/**
 * In-game menu class (vis-ui implementation)
 *
 * @author Isangeles / Senlin-RE migration
 */
class InGameMenu implements UiElement, MouseListener {
  private final VisWindow menu;
  private final VisDialog exitConfirm;

  private boolean resumeReq;
  private boolean saveReq;
  private boolean loadReq;
  private boolean settingsReq;
  private boolean exitReq;

  /**
   * In-game menu constructor
   *
   * @param gc Game container for superclass
   * @throws GameException On UI failure
   */
  public InGameMenu(GameContainer gc) throws GameException {
    // plain window title (no dedicated lang key in the original menu.lang)
    menu = new VisWindow("Senlin " + pl.isangeles.senlin.SenlinGame.VERSION);
    menu.setMovable(false);
    menu.setResizable(false);
    menu.defaults().padTop(8).padBottom(8);

    VisTextButton resume = addButton(TConnector.getText("menu", "resName"), "igmenu.resume");
    resume.addListener(
        new UiAction(
            () -> {
              resumeReq = true;
              close();
            }));
    VisTextButton save = addButton(TConnector.getText("menu", "sgName"), "igmenu.save");
    save.addListener(
        new UiAction(
            () -> {
              saveReq = true;
            }));
    VisTextButton load = addButton(TConnector.getText("menu", "lgName"), "igmenu.load");
    load.addListener(
        new UiAction(
            () -> {
              loadReq = true;
            }));
    VisTextButton settings = addButton(TConnector.getText("menu", "settName"), "igmenu.settings");
    settings.addListener(
        new UiAction(
            () -> {
              settingsReq = true;
            }));
    // exit confirmation replaces the legacy Warning popup; built BEFORE the
    // buttons that reference it (blank-final fields cannot be captured
    // before definite assignment)
    exitConfirm =
        new VisDialog("Senlin " + pl.isangeles.senlin.SenlinGame.VERSION) {
          @Override
          public void result(Object object) {
            if (object instanceof Boolean && (Boolean) object) {
              exitReq = true;
              close();
            }
          }
        };
    exitConfirm.text(TConnector.getText("menu", "warnConf"));
    exitConfirm.button(TConnector.getText("menu", "yesName"), true);
    exitConfirm.button(TConnector.getText("menu", "noName"), false);
    exitConfirm.setMovable(false);
    exitConfirm.pack();

    VisTextButton exit = addButton(TConnector.getText("menu", "exitName"), "igmenu.exit");
    exit.addListener(
        new UiAction(
            () -> {
              exitConfirm.show(GameWindows.root().getStage());
            }));

    menu.pack();
  }

  /** Builds one menu button (uniform width) and registers it for diagnostics. */
  private VisTextButton addButton(String label, String diagName) {
    VisTextButton button = new VisTextButton(label);
    menu.add(button).growX().minWidth(180).height(40).row();
    if (diagName != null) {
      VisUi.register(diagName, button);
    }
    return button;
  }

  /**
   * Legacy draw hook — the vis-ui stage renders this window on its own, so
   * this is intentionally empty (kept for the UiElement contract).
   *
   * @param x Position on X axis (ignored)
   * @param y Position on Y axis (ignored)
   */
  @Override
  public void draw(float x, float y) {}

  @Override
  public void update() {}

  /**
   * Checks if mouse is over menu
   *
   * @return Boolean value
   */
  public boolean isMouseOver() {
    return GameWindows.pointerOver(menu);
  }

  /**
   * Checks if exit from game is requested
   *
   * @return Boolean value
   */
  public boolean isExitReq() {
    return exitReq;
  }

  /**
   * Checks if resume game is requested
   *
   * @return Boolean value
   */
  public boolean isResumeReq() {
    return resumeReq;
  }

  public boolean isSaveReq() {
    return saveReq;
  }

  public boolean isLoadReq() {
    return loadReq;
  }

  public boolean isSettingsReq() {
    return settingsReq;
  }

  public void open() {
    if (menu.getStage() == null) GameWindows.show(menu);
    reset();
  }

  public void close() {
    GameWindows.hide(menu);
    if (exitConfirm.getStage() != null) exitConfirm.hide();
    reset();
  }

  /** Resets menu to default state */
  public void reset() {
    resumeReq = false;
    saveReq = false;
    loadReq = false;
    settingsReq = false;
    exitReq = false;
  }

  public void saveReq(boolean saveReq) {
    this.saveReq = saveReq;
  }

  public void loadReq(boolean loadReq) {
    this.loadReq = loadReq;
  }

  public void settingsReq(boolean settingsReq) {
    this.settingsReq = settingsReq;
  }

  public boolean isOpenReq() {
    return menu.getStage() != null;
  }

  @Override
  public void inputEnded() {}

  @Override
  public void inputStarted() {}

  @Override
  public boolean isAcceptingInput() {
    return isOpenReq();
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
    // clicks are handled by vis-ui buttons; kept for the MouseListener contract
  }

  @Override
  public void mouseWheelMoved(int change) {}

  @Override
  public String toString() {
    return "InGameMenu[open=" + isOpenReq() + "]";
  }
}
