/*
 * ComponentListener.java
 *
 * GUI component listener, replaces org.newdawn.slick.gui.ComponentListener.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Listener for GUI component events. */
public interface ComponentListener {
  /**
   * Called when component is activated (e.g. ENTER pressed in text field).
   *
   * @param source Activated component
   */
  void componentActivated(AbstractComponent source);
}
