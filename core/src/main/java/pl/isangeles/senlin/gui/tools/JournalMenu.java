/*
 * JournalMenu.java
 *
 * Quest journal window as a vis-ui window.
 *
 * The legacy version drew a ScrollableList, a TextBlock and a close button
 * with hand-computed offsets; selection was polled in update() through the
 * custom ScrollableList. This version builds a VisWindow with a scrolling
 * quest button list (VisScrollPane) and a wrapped description label; the
 * public contract (open/close/reset/isOpenReq/draw/update/isMouseOver) is
 * unchanged for UserInterface and BottomBar.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.tools;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisWindow;
import pl.isangeles.senlin.core.character.Character;
import pl.isangeles.senlin.core.quest.Quest;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.GameInput;
import pl.isangeles.senlin.engine.MouseListener;
import pl.isangeles.senlin.gui.visui.GameWindows;
import pl.isangeles.senlin.gui.visui.UiAction;
import pl.isangeles.senlin.states.GameWorld;
import pl.isangeles.senlin.util.TConnector;

/**
 * Quest journal window class (vis-ui implementation)
 *
 * @author Isangeles / Senlin-RE migration
 */
class JournalMenu implements UiElement, MouseListener {
  private final Character player;
  private final VisWindow window;
  private final VisTable questListTable;
  private final VisLabel questDesc;

  private Quest selectedQuest;

  /**
   * Journal menu constructor
   *
   * @param gc Slick game container
   * @param gw Game world
   * @param player Player character
   * @throws GameException On UI failure
   */
  public JournalMenu(GameContainer gc, GameWorld gw, Character player) throws GameException {
    this.player = player;
    window = new VisWindow(TConnector.getText("ui", "jMenuQuests"));
    window.setMovable(false);
    window.setResizable(false);
    window.defaults().pad(6);

    // ---- left: scrolling quest list ----
    questListTable = new VisTable();
    VisScrollPane questListScroll = new VisScrollPane(questListTable);
    questListScroll.setScrollingDisabled(true, false);
    questListScroll.setFadeScrollBars(false);
    window.add(questListScroll).size(240, 340).padRight(12).top();

    // ---- right: description of the selected quest ----
    questDesc = new VisLabel("", Align.left);
    questDesc.setWrap(true);
    window.add(questDesc).size(300, 340).top().row();

    // ---- close button ----
    VisTextButton closeB = new VisTextButton(TConnector.getText("ui", "winClose"));
    closeB.addListener(
        new UiAction(
            () -> {
              close();
            }));
    window.add(closeB).width(120).height(40).colspan(2).center().row();
    window.pack();
  }

  /** Fills the quest list (one button per active quest). */
  private void refreshQuests() {
    questListTable.clear();
    for (Quest quest : player.getQuests()) {
      Quest questRef = quest;
      VisTextButton questB = new VisTextButton(questRef.getName());
      questB.getLabel().setAlignment(Align.left);
      questB.addListener(
          new UiAction(
              () -> {
                selectedQuest = questRef;
                StringBuilder sb = new StringBuilder();
                for (String infoLine : questRef.getInfo()) {
                  if (sb.length() > 0) sb.append("\n\n");
                  sb.append(infoLine);
                }
                questDesc.setText(sb.toString());
              }));
      questListTable.add(questB).growX().height(36).row();
    }
    questListTable.pack();
  }

  /** Legacy draw hook — the vis-ui stage renders this window (intentionally empty). */
  @Override
  public void draw(float x, float y) {}

  @Override
  public void update() {
    // legacy polled list selection here; vis-ui buttons select directly
  }

  @Override
  public void reset() {
    selectedQuest = null;
    questDesc.setText("");
    refreshQuests();
  }

  public void open() {
    if (window.getStage() == null) GameWindows.show(window);
    refreshQuests();
    questDesc.setText("");
    selectedQuest = null;
  }

  public void close() {
    GameWindows.hide(window);
    reset();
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
    // handled by vis-ui widgets; kept for the MouseListener contract
  }

  @Override
  public void mouseWheelMoved(int change) {}
}
