/*
 * VisUi.java
 *
 * Central vis-ui (scene2d) integration.
 *
 * Replaces the hand-written coordinate layouts of the menu screens with
 * a layout-managed widget tree:
 *   - one shared Stage (StretchViewport on the game design resolution),
 *   - skin built from the vis-ui default atlas + CJK TrueType font
 *     generated through gdx-freetype (size from Settings.getUiFontSize()),
 *   - input: stage is prepended to the existing GameInput processor via
 *     InputMultiplexer, so vis-ui widgets get events first and every click
 *     they do not consume falls through to the legacy listener chain,
 *   - per-state root tables are attached in BasicGameState.show()/hide().
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.gui.visui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import pl.isangeles.senlin.engine.FontStore;
import pl.isangeles.senlin.util.Fs;
import pl.isangeles.senlin.util.Settings;

/**
 * vis-ui bootstrap: skin (CJK font), shared stage, input integration and
 * per-state root table lifecycle. Also keeps a small name-to-actor registry
 * used by the diagnostics autopilot to simulate real clicks.
 */
public final class VisUi {
  private static boolean initialized;
  private static Skin skin;
  private static Stage stage;
  private static Table activeRoot;

  /** Name-to-actor registry for diagnostics (autopilot clicks). */
  private static final Map<String, Actor> actors = new HashMap<>();

  private VisUi() {}

  /**
   * Loads vis-ui skin (default atlas + CJK generated font). Must be called
   * once on the GL thread (from StateBasedGame.create).
   */
  public static void init() {
    if (initialized) {
      return;
    }
    initialized = true;
    skin = buildSkin();
    com.kotcrab.vis.ui.VisUI.load(skin);
  }

  /**
   * Builds vis-ui skin: default atlas from the vis-ui jar + CJK bitmap font
   * generated from NotoSansSC (fallback SIMSUN) at the configured size.
   */
  private static Skin buildSkin() {
    FreeTypeFontGenerator generator =
        new FreeTypeFontGenerator(fontHandle("font/NotoSansSC-Regular.ttf", "font/SIMSUN.ttf"));

    FreeTypeFontParameter main = new FreeTypeFontParameter();
    main.size = Settings.getUiFontSize();
    main.characters = FontStore.getCharset();
    // stage camera is y-up (scene2d convention): glyphs must NOT be flipped
    main.flip = false;
    main.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    main.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    // allow multiple 1024x1024 pages for the large CJK charset
    main.packer = new PixmapPacker(1024, 1024, Pixmap.Format.RGBA8888, 2, false);
    BitmapFont mainFont = generator.generateFont(main);

    FreeTypeFontParameter small = new FreeTypeFontParameter();
    small.size = Math.max(10, Settings.getUiFontSize() - 2);
    small.characters = FontStore.getCharset();
    small.flip = false;
    small.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    small.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    small.packer = new PixmapPacker(1024, 1024, Pixmap.Format.RGBA8888, 2, false);
    BitmapFont smallFont = generator.generateFont(small);
    generator.dispose();

    Skin newSkin = new Skin();
    newSkin.add("default-font", mainFont, BitmapFont.class);
    newSkin.add("small-font", smallFont, BitmapFont.class);
    newSkin.addRegions(
        new TextureAtlas(Gdx.files.classpath("com/kotcrab/vis/ui/skin/x1/uiskin.atlas")));
    // vis-ui widget styles; font section removed, fonts are pre-added above
    newSkin.load(Gdx.files.classpath("visui/uiskin-cjk.json"));
    return newSkin;
  }

  /** Returns first existing font file handle (preferred, fallback). */
  private static FileHandle fontHandle(String preferred, String fallback) {
    File preferredFile = Fs.internal(preferred);
    if (preferredFile.exists()) {
      return Gdx.files.absolute(preferredFile.getAbsolutePath());
    }
    return Gdx.files.absolute(Fs.internal(fallback).getAbsolutePath());
  }

  /**
   * Creates the shared stage and installs the input multiplexer. Called
   * separately from {@link #init()} so that the stage exists only after the
   * legacy input processor is known.
   *
   * @param designWidth Game design width (game.conf resolution)
   * @param designHeight Game design height
   * @param legacyInput Existing input processor (GameInput)
   */
  public static void createStage(
      int designWidth, int designHeight, com.badlogic.gdx.InputProcessor legacyInput) {
    if (stage != null) {
      return;
    }
    stage = new Stage(new StretchViewport(designWidth, designHeight));
    Gdx.input.setInputProcessor(new InputMultiplexer(stage, legacyInput));
  }

  /** Returns vis-ui skin (null before init). */
  public static Skin skin() {
    return skin;
  }

  /** Returns shared stage (null before createStage). */
  public static Stage stage() {
    return stage;
  }

  /**
   * Replaces the active state root table (called from BasicGameState
   * show/hide). Null clears the stage.
   *
   * @param root New root table or null
   */
  public static void setActiveRoot(Table root) {
    if (stage == null) {
      return;
    }
    activeRoot = root;
    stage.getRoot().clear();
    if (root != null) {
      root.setFillParent(true);
      stage.addActor(root);
    }
  }

  /**
   * Renders the active vis-ui tree (called once per frame after the game
   * painter finished its own batch).
   */
  public static void renderFrame(float delta) {
    if (stage == null || activeRoot == null) {
      return;
    }
    stage.act(Math.min(delta, 0.1f));
    stage.draw();
  }

  /** Updates stage viewport on window resize. */
  public static void resize(int width, int height) {
    if (stage != null) {
      stage.getViewport().update(width, height, true);
    }
  }

  /** Disposes skin and stage (application shutdown). */
  public static void dispose() {
    if (stage != null) {
      stage.dispose();
      stage = null;
    }
    if (skin != null) {
      skin.dispose();
      skin = null;
    }
    if (initialized && com.kotcrab.vis.ui.VisUI.isLoaded()) {
      com.kotcrab.vis.ui.VisUI.dispose();
    }
    initialized = false;
  }

  /**
   * Registers a widget under a diagnostic name (autopilot clicks).
   *
   * @param name Widget name, e.g. "menu.newGame"
   * @param actor Widget actor
   */
  public static void register(String name, Actor actor) {
    actors.put(name, actor);
  }

  /** Returns registered actor or null. */
  public static Actor actor(String name) {
    return actors.get(name);
  }
}
