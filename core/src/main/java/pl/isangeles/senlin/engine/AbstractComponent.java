/*
 * AbstractComponent.java
 *
 * Base GUI component, replaces org.newdawn.slick.gui.AbstractComponent.
 * Minimal surface: component activation notifications.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Base class for interactive GUI components. */
public abstract class AbstractComponent {
  /** Component activation notification (e.g. ENTER in text field). */
  public static final int EVENT_COMPONENT_ACTIVATED = 0;

  private final GameContainer container;
  private ComponentListener[] listeners;

  /**
   * Creates component.
   *
   * @param container Game container
   */
  public AbstractComponent(GameContainer container) {
    this.container = container;
    this.listeners = new ComponentListener[0];
  }

  /**
   * Returns game container of this component.
   *
   * @return Game container
   */
  public GameContainer getContainer() {
    return container;
  }

  /**
   * Adds component listener.
   *
   * @param listener Listener to add
   */
  public void addListener(ComponentListener listener) {
    ComponentListener[] updated = new ComponentListener[listeners.length + 1];
    System.arraycopy(listeners, 0, updated, 0, listeners.length);
    updated[listeners.length] = listener;
    listeners = updated;
  }

  /** Notifies all listeners about component activation. */
  protected void notifyActivated() {
    for (ComponentListener listener : listeners) {
      listener.componentActivated(this);
    }
  }
}
