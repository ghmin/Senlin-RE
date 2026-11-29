/*
 * UiAction.java
 *
 * Tiny adapter turning a Runnable into a scene2d ChangeListener, so widget
 * callbacks read like direct action handlers:
 *   button.addListener(new UiAction(() -> game.enterState(1)));
 *
 * Replaces the old pattern of polling isMouseOver() in state.mouseReleased()
 * and deferring the action through a flag processed in update().
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.visui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

/** Runnable-to-ChangeListener adapter for vis-ui/scene2d widgets. */
public class UiAction extends ChangeListener {
  private final Runnable action;

  /**
   * Creates listener executing given action on widget change (click).
   *
   * @param action Action to run
   */
  public UiAction(Runnable action) {
    this.action = action;
  }

  @Override
  public void changed(ChangeEvent event, Actor actor) {
    action.run();
  }
}
