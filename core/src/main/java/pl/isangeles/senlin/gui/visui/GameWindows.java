/*
 * GameWindows.java
 *
 * vis-ui window layer for the in-game (GameWorld) UI.
 *
 * The menu screens already render their whole layout through the shared
 * vis-ui Stage (per-state root tables). The game world, however, keeps its
 * HUD in the legacy hand-drawn InterfaceObject system and only its POPUP
 * windows (in-game menu, journal, wait/rest, dialogs, ...) are being
 * migrated to vis-ui step by step.
 *
 * This class is the attach point for those migrated windows:
 *   - the returned root table is attached to the shared stage while the
 *     GameWorld state is active (GameWorld.visUiRoot()),
 *   - a transparent full-screen blocker consumes clicks outside an open
 *     window, so the map no longer receives clicks "through" popups
 *     (same behaviour as the legacy isMouseOver() lock, without the
 *     per-window coordinate math),
 *   - windows are centered on open and removed from the stage on close.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.visui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.VisWindow;
import java.util.ArrayList;
import java.util.List;

/**
 * Game-world vis-ui window layer (stage root for the GameWorld state).
 *
 * @author Senlin-RE migration
 */
public final class GameWindows {
  /** Root table attached to the shared stage for the GameWorld state. */
  private static final Table ROOT = new Table();
  /** Transparent full-screen actor that swallows clicks behind open windows. */
  private static final Table BLOCKER = new Table();
  /** Currently open windows (z-ordered by insertion). */
  private static final List<VisWindow> openWindows = new ArrayList<>();

  static {
    ROOT.setFillParent(true);
    BLOCKER.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
    BLOCKER.addListener(
        new InputListener() {
          @Override
          public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            // consume: clicks outside the top window never reach the map
            return true;
          }

          @Override
          public boolean mouseMoved(InputEvent event, float x, float y) {
            return true;
          }

          @Override
          public boolean scrolled(
              InputEvent event, float x, float y, float amountX, float amountY) {
            return true;
          }
        });
    ROOT.add(BLOCKER).grow();
    ROOT.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.childrenOnly);
  }

  private GameWindows() {}

  /** Returns the layer root (attached to the stage by GameWorld.visUiRoot()). */
  public static Table root() {
    return ROOT;
  }

  /**
   * Opens (shows) a window: centered, above the blocker.
   *
   * The window is added to the STAGE itself (not to the root table): a
   * fill-parent Table would force its own cell layout on the window and
   * override VisWindow.centerWindow(). Direct stage children are removed
   * automatically when the state root is swapped (stage.getRoot().clear()
   * in VisUi.setActiveRoot), which also closes all game windows on state
   * changes.
   *
   * @param window Window to show
   */
  public static void show(VisWindow window) {
    if (window.getStage() != null) {
      return; // already shown
    }
    openWindows.remove(window);
    com.badlogic.gdx.scenes.scene2d.Stage stage = VisUi.stage();
    if (stage == null) {
      return;
    }
    stage.addActor(window);
    openWindows.add(window);
    BLOCKER.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
    window.pack();
    window.centerWindow();
  }

  /**
   * Closes a window and removes it from the stage.
   *
   * @param window Window to hide
   */
  public static void hide(VisWindow window) {
    openWindows.remove(window);
    window.remove();
    if (openWindows.isEmpty()) {
      BLOCKER.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
    }
  }

  /** True if at least one game window is currently open. */
  public static boolean anyOpen() {
    return !openWindows.isEmpty();
  }

  /**
   * Checks whether the current pointer position is inside the given actor
   * (stage coordinates, y-up).
   *
   * @param actor Actor to test
   * @return True if pointer is over the actor
   */
  public static boolean pointerOver(Actor actor) {
    if (actor.getStage() == null || !actor.isVisible()) {
      return false;
    }
    com.badlogic.gdx.math.Vector2 stagePos =
        actor.getStage().screenToStageCoordinates(
            new com.badlogic.gdx.math.Vector2(
                com.badlogic.gdx.Gdx.input.getX(), com.badlogic.gdx.Gdx.input.getY()));
    float x = stagePos.x;
    float y = stagePos.y;
    return x >= actor.getX()
        && x <= actor.getX() + actor.getWidth()
        && y >= actor.getY()
        && y <= actor.getY() + actor.getHeight();
  }
}
