/*
 * StateBasedGame.java
 *
 * State game backed by com.badlogic.gdx.Game, replacing
 * org.newdawn.slick.state.StateBasedGame. Creates the engine subsystems
 * (camera, painter, input), initializes states through initStatesList
 * and translates enterState into libGDX screen switching.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * State-based game core. Subclasses implement {@link #initStatesList(GameContainer)}
 * exactly like in Slick2D.
 */
public abstract class StateBasedGame extends com.badlogic.gdx.Game {
  private final String title;
  private final Map<Integer, BasicGameState> states = new LinkedHashMap<>();
  private GameContainer container;
  private Painter painter;
  private GameInput input;

  /**
   * Creates state game with given title.
   *
   * @param title Game title
   */
  public StateBasedGame(String title) {
    this.title = title;
  }

  /**
   * Returns game title.
   *
   * @return Game title
   */
  public String getTitle() {
    return title;
  }

  /**
   * Initializes state list, mirrors slick initStatesList(container).
   *
   * @param container Game container
   * @throws GameException On init failure
   */
  public abstract void initStatesList(GameContainer container) throws GameException;

  @Override
  public void create() {
    Gdx.app.setLogLevel(3);// debug
    // design resolution from game.conf (Slick ScalableGame replacement)
    int[] res = pl.isangeles.senlin.util.Settings.getResolution();
    int designWidth = res[0];
    int designHeight = res[1];

    OrthographicCamera camera = new OrthographicCamera();
    camera.setToOrtho(true, designWidth, designHeight); // y-down, like Slick2D
    camera.update();

    SpriteBatch batch = new SpriteBatch();
    painter = new Painter(batch, camera, designWidth, designHeight);
    input = new GameInput(designWidth, designHeight);
    Gdx.input.setInputProcessor(input);
    container = new GameContainer(input, painter);

    // vis-ui: skin (CJK font) + shared stage prepended to the input chain
    pl.isangeles.senlin.gui.visui.VisUi.init();
    pl.isangeles.senlin.gui.visui.VisUi.createStage(designWidth, designHeight, input);

    try {
      initStatesList(container);
    } catch (GameException e) {
      throw new com.badlogic.gdx.utils.GdxRuntimeException("Unable to initialize states", e);
    }
  }

  /**
   * Registers state and initializes it (slick StateBasedGame.addState semantics).
   * States are also registered as input listeners; input dispatch itself is
   * gated by isAcceptingInput() so only the active state receives events.
   *
   * @param state State to add
   */
  public void addState(BasicGameState state) {
    states.put(state.getID(), state);
    state.container = container;
    state.game = this;
    input.addMouseListener(state);
    input.addKeyListener(state);
    try {
      state.init(container, this);
    } catch (GameException e) {
      throw new com.badlogic.gdx.utils.GdxRuntimeException(
              "Unable to initialize state " + state.getID(), e);
    }
  }

  /**
   * Switches to state with given id. When several states share the same id,
   * the most recently registered one wins (matches the dynamic
   * LoadingScreen/GameWorld registration pattern of the original game).
   *
   * @param id State id
   */
  public void enterState(int id) {
    BasicGameState state = states.get(id);
    if (state != null) {
      setScreen(state);
    }
  }

  /**
   * Returns state with given id.
   *
   * @param id State id
   * @return State or null
   */
  public BasicGameState getState(int id) {
    return states.get(id);
  }

  /**
   * Returns game container.
   *
   * @return Game container
   */
  public GameContainer getContainer() {
    return container;
  }

  @Override
  public void dispose() {
    pl.isangeles.senlin.gui.visui.VisUi.dispose();
    FontStore.dispose();
    painter.getBatch().dispose();
  }

}
