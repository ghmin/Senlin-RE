/*
 * BasicGameState.java
 *
 * Game state backed by com.badlogic.gdx.Screen lifecycle, replacing
 * org.newdawn.slick.state.BasicGameState. Method signatures follow the
 * Slick2D surface used by the game states
 * (init/render/update/getID, container + game + graphics).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;

/** Single game state (menu, world, loading screen...). */
public abstract class BasicGameState implements com.badlogic.gdx.Screen, MouseListener, KeyListener {
  /** Cached game container passed to slick-style callbacks. */
  protected GameContainer container;
  /** Cached state game passed to slick-style callbacks. */
  protected StateBasedGame game;

  /**
   * Initializes state, mirrors slick init(container, game).
   *
   * @param container Game container
   * @param game State game
   * @throws GameException On init failure
   */
  public abstract void init(GameContainer container, StateBasedGame game) throws GameException;

  /**
   * Renders state, mirrors slick render(container, game, g).
   *
   * @param container Game container
   * @param game State game
   * @param g Painter
   * @throws GameException On render failure
   */
  public abstract void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException;

  /**
   * Updates state, mirrors slick update(container, game, delta).
   *
   * @param container Game container
   * @param game State game
   * @param delta Time in milliseconds since last frame
   * @throws GameException On update failure
   */
  public abstract void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException;

  /**
   * Returns state id (used by StateBasedGame.enterState).
   *
   * @return State id
   */
  public abstract int getID();

  // ---- slick input listener defaults (states override what they need) ----

  @Override
  public void mouseWheelMoved(int change) {}

  @Override
  public void mouseClicked(int button, int x, int y, int clickCount) {}

  @Override
  public void mousePressed(int button, int x, int y) {}

  @Override
  public void mouseReleased(int button, int x, int y) {}

  @Override
  public void mouseDragged(int oldx, int oldy, int newx, int newy) {}

  @Override
  public void mouseMoved(int oldx, int oldy, int newx, int newy) {}

  @Override
  public void keyPressed(int key, char c) {}

  @Override
  public void keyReleased(int key, char c) {}

  @Override
  public void inputStarted() {}

  @Override
  public void inputEnded() {}

  @Override
  public boolean isAcceptingInput() {
    // events only reach the active state, like the slick container did
    return game != null && game.getScreen() == this;
  }

  @Override
  public void setInput(GameInput input) {}

  // ---- libGDX Screen lifecycle bridging ----

  @Override
  public void show() {
    // attach this state's vis-ui root table (null for states without vis-ui)
    pl.isangeles.senlin.gui.visui.VisUi.setActiveRoot(visUiRoot());
  }

  /**
   * Returns the vis-ui root table of this state (null = state does not use
   * vis-ui). Converted menu states override this to return their layout
   * table; the engine attaches it to the shared stage on every show().
   *
   * @return vis-ui root table or null
   */
  protected com.badlogic.gdx.scenes.scene2d.ui.Table visUiRoot() {
    return null;
  }

  @Override
  public void render(float delta) {
    pl.isangeles.senlin.util.Diag.frame();
    Painter painter = container.getGraphics();
    painter.beginFrame();
    try {
      update(container, game, Math.round(delta * 1000f));
      render(container, game, painter);


    } catch (GameException e) {
      throw new com.badlogic.gdx.utils.GdxRuntimeException("State render/update failure", e);
    } finally {
      painter.endFrame();
    }
    // vis-ui stage (menu states) draws on top of the game render
    if (!pl.isangeles.senlin.util.Diag.skipStage) pl.isangeles.senlin.gui.visui.VisUi.renderFrame(delta);
  }

  @Override
  public void resize(int width, int height) {
    pl.isangeles.senlin.gui.visui.VisUi.resize(width, height);
  }

  @Override
  public void pause() {}

  @Override
  public void resume() {}

  @Override
  public void hide() {
    // detach vis-ui root when leaving the state
    pl.isangeles.senlin.gui.visui.VisUi.setActiveRoot(null);
  }

  @Override
  public void dispose() {}


}
