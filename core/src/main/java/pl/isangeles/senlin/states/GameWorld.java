/*
 * GameWorld.java
 *
 * Copyright 2017-2018 Dariusz Sikora <dev@isangeles.pl>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301, USA.
 *
 *
 */
package pl.isangeles.senlin.states;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import pl.isangeles.senlin.engine.GameContainer;
import pl.isangeles.senlin.engine.Painter;
import pl.isangeles.senlin.engine.Image;
import pl.isangeles.senlin.engine.GameException;
import pl.isangeles.senlin.engine.Screenshot;
import pl.isangeles.senlin.engine.BasicGameState;
import pl.isangeles.senlin.engine.StateBasedGame;
import pl.isangeles.senlin.engine.TiledMap;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import pl.isangeles.senlin.audio.AudioPlayer;
import pl.isangeles.senlin.cli.CommandInterface;
import pl.isangeles.senlin.cli.Log;
import pl.isangeles.senlin.cli.Script;
import pl.isangeles.senlin.core.Chapter;
import pl.isangeles.senlin.core.TargetableObject;
import pl.isangeles.senlin.core.WorldTime;
import pl.isangeles.senlin.core.ai.CharacterAi;
import pl.isangeles.senlin.core.character.Character;
import pl.isangeles.senlin.core.day.Day;
import pl.isangeles.senlin.core.out.CharacterOut;
import pl.isangeles.senlin.data.area.Area;
import pl.isangeles.senlin.data.area.Exit;
import pl.isangeles.senlin.data.area.Scenario;
import pl.isangeles.senlin.data.save.SaveElement;
import pl.isangeles.senlin.data.save.SaveEngine;
import pl.isangeles.senlin.data.save.SavedGame;
import pl.isangeles.senlin.graphic.FogOfWar;
import pl.isangeles.senlin.gui.tools.UserInterface;
import pl.isangeles.senlin.util.Coords;
import pl.isangeles.senlin.util.Position;
import pl.isangeles.senlin.util.Settings;
import pl.isangeles.senlin.util.TConnector;

/**
 * State for game world
 *
 * @author Isangeles
 */
public class GameWorld extends BasicGameState implements SaveElement {
  // DIAG bisection switches for the right-edge "phantom strip": when true the
  // corresponding render stage is skipped entirely for the next frame(s)
  public static boolean diagSkipFow;
  public static boolean diagSkipDay;
  public static boolean diagSkipUi;
  public static boolean diagSkipMap;
  public static boolean diagSkipStage;
  private Chapter chapter;
  private Scenario activeScenario;
  private Day day;
  private FogOfWar fow;
  private Character player;
  private Area area;
  private Area mainArea;
  private List<Area> subAreas;
  private CharacterAi npcsAi;
  private UserInterface ui;
  private CommandInterface cui;
  private AudioPlayer gwMusic;
  private Exit exitToNewArea;
  private boolean changeAreaReq;
  private boolean nextChapterReq;
  private boolean combat;
  private int waitForRender;
  private final WorldTime updateTime = new WorldTime(0, 0);
  /**
   * Creates game world for new game
   *
   * @param player Player character
   * @param ui User interface
   */
  public GameWorld(Character player, Chapter chapter) {
    this.player = player;
    this.chapter = chapter;
    activeScenario = chapter.getActiveScenario();
    if (activeScenario == null) throw new NullPointerException("Initial scenario not found");
    else activeScenario.addQuestsToStart(player);
    Global.setChapter(chapter);
  }
  /**
   * Creates game world for saved game
   *
   * @param savedGame Saved game
   */
  public GameWorld(SavedGame savedGame) {
    player = savedGame.getPlayer();
    day = savedGame.getDay();
    chapter = savedGame.getChapter();
    activeScenario = chapter.getActiveScenario();
    activeScenario.addQuestsToStart(player);
    Global.setChapter(chapter);
  }
  /**
   * Sets game world for specified PC and chapter
   *
   * @param player Player character
   * @param chapter Game module chapter
   */
  public void setupWorld(Character player, Chapter chapter) {
    this.player = player;
    this.chapter = chapter;
    activeScenario = chapter.getActiveScenario();
    if (activeScenario == null) throw new NullPointerException("Initial scenario not found");
    else activeScenario.addQuestsToStart(player);
    Global.setChapter(chapter);
    player.setArea(null);

    System.gc(); // to clean old setup
  }
  /**
   * Sets specified GUI as game GUI
   *
   * @param gui UserInterface object
   */
  public void setGui(UserInterface gui) {
    ui = gui;
  }
  /** DIAG: opens the quest journal (autopilot visual verification). */
  public void diagOpenJournal() {
    if (ui != null) ui.diagOpenJournal();
  }
  /** DIAG: exposes the UI (autopilot camera/zoom/pointer checks). */
  public UserInterface diagUi() {
    return ui;
  }
  /** DIAG: opens the wait window (autopilot visual verification). */
  public void diagOpenWait() {
    if (ui != null) ui.diagOpenWait();
  }
  /** DIAG: closes all migrated vis-ui windows. */
  public void diagCloseVisWindows() {
    if (ui != null) ui.diagCloseVisWindows();
  }
  /**
   * Sets specified CLI as game CLI
   *
   * @param cli Game command line interface
   */
  public void setCli(CommandInterface cli) {
    cui = cli;
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#init(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame)
   */
  @Override
  public void init(GameContainer container, StateBasedGame game) throws GameException {
    MainMenu.getMusicPlayer().stop();
    try {
      gwMusic = new AudioPlayer();
      gwMusic.createPlaylist("idle");
      gwMusic.createPlaylist("combat");
      gwMusic.createPlaylist("special");
      // gwMusic.playRandomFrom("idle", 1.0f, Settings.getMusicVol());

      if (day == null) day = new Day();
      fow = new FogOfWar();

      mainArea = activeScenario.getMainArea();
      subAreas = activeScenario.getSubAreas();

      if (player.getCurrentArea() == null) {
        area = mainArea;
        area.getCharacters().add(player);
        player.setArea(area);
      } else {
        area = player.getCurrentArea();
        area.getCharacters().add(player);
      }
      area.addMusic(gwMusic);
      gwMusic.addAllTo("special", "special");

      npcsAi = new CharacterAi();
      npcsAi.addNpcs(mainArea.getNpcs());
      for (Area subArea : subAreas) {
        npcsAi.addNpcs(subArea.getCharactersExcept(player));
      }
    } catch (GameException | IOException e) {
      System.err.println("Error message: " + e.getMessage());
    }
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#render(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, org.newdawn.slick.Painter)
   */
  @Override
  public void render(GameContainer container, StateBasedGame game, Painter g)
      throws GameException {
    // NOTE: the Slick2D-era Toolkit.getDefaultToolkit().sync() flush was removed:
    // LWJGL3 handles frame pacing/vsync itself, and the AWT X11 toolkit crashes
    // on systems without libXtst
    if (ui != null) {
      // game world
      g.translate(-ui.getCamera().getPos().x, -ui.getCamera().getPos().y);
      g.scale(ui.getCamera().getZoom(), ui.getCamera().getZoom());
      // map
      if (diagSkipMap) {
        // still keep the transform touches identical
      } else if (Settings.getMapRenderType().equals("full")) area.getMap().render(0, 0);
      else if (Settings.getMapRenderType().equals("light")) renderLightMap(area.getMap(), g);
      // interface pointers
      ui.drawPointners();
      // objects
      for (TargetableObject object : area.getObjects()) {
        if (player.isNearby(object)) {
          object.draw(Coords.getSize(1f));
          object.playSound();
        }
      }
      for (Exit exit : area.getExits()) {
        if (player.isNearby(exit.getPos().toArray())) exit.draw();
      }
      for (Character npc : area.getNpcs()) {
        if (player.isNearby(npc)) npc.draw();
      }
      player.draw();
      if (!diagSkipFow && !Settings.getFowType().equals("off")) drawFOW(g);
      // interface
      g.resetTransform();
      if (!diagSkipDay) day.draw();
      if (!diagSkipUi) ui.draw(g);
      // DIAG probe: world census + camera, once
      if (pl.isangeles.senlin.util.Diag.ON) {
        if (pl.isangeles.senlin.util.Diag.uiOnceProbe("gameworld.census")) {
          pl.isangeles.senlin.util.Diag.raw(
              "gameworld | objects="
                  + area.getObjects().size()
                  + " npcs="
                  + area.getNpcs().size()
                  + " exits="
                  + area.getExits().size()
                  + " playerPos="
                  + player.getPosition()[0]
                  + ","
                  + player.getPosition()[1]
                  + " camPos="
                  + ui.getCamera().getPos().x
                  + ","
                  + ui.getCamera().getPos().y
                  + " camZoom="
                  + ui.getCamera().getZoom()
                  + " mapRenderType="
                  + Settings.getMapRenderType()
                  + " fowType="
                  + Settings.getFowType());
          int drawnObjects = 0;
          for (TargetableObject object : area.getObjects()) {
            if (player.isNearby(object)) drawnObjects++;
          }
          int drawnNpcs = 0;
          for (Character npc : area.getNpcs()) {
            if (player.isNearby(npc)) drawnNpcs++;
          }
          pl.isangeles.senlin.util.Diag.raw(
              "gameworld | nearby(drawn) objects="
                  + drawnObjects
                  + " npcs="
                  + drawnNpcs);
          // control draw: known-good tile texture at player world pos
          try {
            Image ctrl =
                new Image("graphic/sprite/avatar/f-cloth-1222211-80x90.png");
            ctrl.draw(player.getPosition()[0], player.getPosition()[1], 1.5f);
            pl.isangeles.senlin.util.Diag.raw(
                "gameworld | CONTROL draw full sheet at player pos ("
                    + player.getPosition()[0]
                    + ","
                    + player.getPosition()[1]
                    + ") size "
                    + ctrl.getWidth()
                    + "x"
                    + ctrl.getHeight());
          } catch (Exception e) {
            pl.isangeles.senlin.util.Diag.raw("gameworld | CONTROL draw failed: " + e);
          }
        }
      }

      if (ui.takeScreenshotReq()) {
        try {
          printScreen(g);
        } catch (IOException | GameException e) {
          Log.addSystem("Fail to save screenshot! msg//" + e.getMessage());
        }
      }
    }
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.GameState#update(org.newdawn.slick.GameContainer, org.newdawn.slick.state.StateBasedGame, int)
   */
  @Override
  public void update(GameContainer container, StateBasedGame game, int delta)
      throws GameException {
    if (ui != null) {
      ui.update(container);
      if (ui.takeSaveReq() == true) {
        try {
          SaveEngine.save(player, this, ui, ui.getSaveName());
        } catch (ParserConfigurationException | TransformerException e) {
          Log.addSystem("save_builder_fail_msg///" + e.getMessage());
        }
      }
      if (ui.takeLoadReq() == true) {
        game.addState(new LoadingScreen(ui.getLoadName()));
        game.getState(4).init(container, game);
        ui.closeAll();
        System.gc();
        game.enterState(4);
      }
      if (ui.isExitReq()) container.exit();
    }

    if (!isPause()) {
      if (ui.isAlertReq()) // to clear game pause alert
      ui.clearAlert();

      day.update(delta);

      if (!gwMusic.getActivePlaylist().equals("special")) {
        if (combat && !gwMusic.getActivePlaylist().equals("combat")) {
          gwMusic.stop();
          gwMusic.playRandomFrom("combat", 1.0f, Settings.getMusicVol());
        } else if (!combat && !gwMusic.getActivePlaylist().equals("idle")) {
          gwMusic.stop();
          gwMusic.playRandomFrom("idle", 1.0f, Settings.getMusicVol());
        }
      } else {
        if (!gwMusic.isPlayling()) {
          gwMusic.playRandomFrom("idle", 1.0f, Settings.getMusicVol());
        }
      }

      CharacterOut out = player.update(delta);
      if (out != CharacterOut.SUCCESS) Log.addWarning(out.toString());

      npcsAi.update(delta);
      combat = npcsAi.isAttacked(player);
      for (Character npc : area.getCharactersExcept(player)) {
        npc.update(delta);
      }
      for (TargetableObject object : area.getObjects()) {
        object.update(delta);
      }

      if (changeAreaReq && exitToNewArea != null) {
        if (waitForRender <= 0) // to let UI to display appropriate message
        {
          if (exitToNewArea.getScenarioId().equals(activeScenario.getId()))
            changeArea(exitToNewArea);
          else changeScenario(exitToNewArea, container, game);

          waitForRender = 0;
        } else waitForRender--;
      }
      if (nextChapterReq) {
        changeChapterNext(container, game);
      }

      if (cui != null) activeScenario.runScripts(cui, delta);

      if (day.getTime().equals(updateTime)) {
        Log.addSystem("game word update time"); // DEBUG
        /*
        Runnable r = new Runnable()
        {
               public void run()
               {
                activeScenario.respawnMobs(); //TODO 'no opengl context' problem
               }
           };
           new Thread(r).start();
           */
      }
    } else {
      if (ui != null) ui.setAlert(TConnector.getText("ui", "pauseAlert"));
    }
  }
  /**
   * Returns active chapter
   *
   * @return Module chapter
   */
  public Chapter getCurrentChapter() {
    return chapter;
  }
  /**
   * Returns current area map
   *
   * @return Tiled map of current area
   */
  public TiledMap getAreaMap() {
    return area.getMap();
  }
  /**
   * Returns current area
   *
   * @return Game world area
   */
  public Area getArea() {
    return area;
  }
  /**
   * Returns main area of current scenario
   *
   * @return Game world area
   */
  public Area getMainArea() {
    Log.addSystem("Change req");
    return mainArea;
  }
  /**
   * Returns list with all sub-areas in current area
   *
   * @return List with game world areas
   */
  public List<Area> getSubAreas() {
    return subAreas;
  }
  /**
   * Returns player character
   *
   * @return Game character owned by player
   */
  public Character getPlayer() {
    return player;
  }
  /**
   * Returns game world music player
   *
   * @return Audio player
   */
  public AudioPlayer getMusiPlayer() {
    return gwMusic;
  }

  public Day getDay() {
    return day;
  }
  /**
   * Return current exit to new area
   *
   * @return Area exit or null if there is now area change request
   */
  public Exit getExitToNewArea() {
    return exitToNewArea;
  }
  /**
   * Adds specified script to active scenario
   *
   * @param script CLI script
   */
  public void addScript(Script script) {
    activeScenario.addScript(script);
  }
  /** Restarts game world music */
  public void replayMusic() {
    gwMusic.stop();
    gwMusic.playRandom(1.0f, Settings.getMusicVol());
  }

  @Override
  public void mouseReleased(int button, int x, int y) {}

  @Override
  public void keyPressed(int key, char c) {}
  /**
   * Requests world to change area to area from specified exit
   *
   * @param exit Game world exit
   */
  public void setChangeAreaReq(Exit exit) {
    // if(getCurrentChapter().containsScenario(exit.getScenarioId()))
    // {
    changeAreaReq = true;
    exitToNewArea = exit;
    waitForRender = 1; // to let UI to display appropriate message
    // }
  }
  /** Requests next chapter of game module */
  public void setNextChapterReq() {
    nextChapterReq = true;
  }
  /**
   * Sets specified scenario as active scenario of game world(also sets area and centers camera)
   *
   * @param scenario Game world scenario
   */
  public void setScenario(Scenario scenario, GameContainer gc) {
    this.activeScenario = scenario;
    activeScenario.addQuestsToStart(player);
    chapter.setScenario(activeScenario.getId(), gc);
    ui.getCamera().centerAt(new Position(player.getPosition()));
  }
  /* (non-Javadoc)
   * @see org.newdawn.slick.state.BasicGameState#getID()
   */
  @Override
  public int getID() {
    return 2;
  }
  /* (non-Javadoc)
   * @see pl.isangeles.senlin.engine.BasicGameState#visUiRoot()
   */
  @Override
  protected com.badlogic.gdx.scenes.scene2d.ui.Table visUiRoot() {
    // game-world vis-ui window layer: hosts the migrated in-game popups
    // (in-game menu, journal, wait/rest window) on the shared stage
    return pl.isangeles.senlin.gui.visui.GameWindows.root();
  }
  /* (non-Javadoc)
   * @see pl.isangeles.senlin.data.save.SaveElement#getSave(org.w3c.dom.Document)
   */
  @Override
  public Element getSave(Document doc) {
    Element worldE = doc.createElement("world");
    worldE.appendChild(chapter.getSave(doc));
    worldE.appendChild(day.getSave(doc));
    return worldE;
  }
  /**
   * Checks if game should be paused
   *
   * @return True if game should be paused, false otherwise
   */
  public boolean isPause() {
    if (ui != null) return ui.isPauseReq();
    else return false;
  }
  /**
   * Checks if area change is requested
   *
   * @return True if area change is requested, false otherwise
   */
  public boolean isChangeAreaReq() {
    return changeAreaReq;
  }
  /** Draws fog of war on all map tiles except these ones in player field of view */
  private void drawFOW(Painter g) {
    int x = 0;
    int y = 0;
    for (int i = 0; i < area.getMap().getHeight(); i++) {
      for (int j = 0; j < area.getMap().getWidth(); j++) {
        Position tilePos = new Position(x, y);
        if (!player.isNearby(new int[] {x, y})
            && (Settings.getFowType().equals("full")
                || tilePos.isIn(Global.getCameraStartPos(), Global.getCameraEndPos())))
          fow.drawTile(x, y, Coords.getScale());

        x += 32;
      }
      x = 0;
      y += 32;
    }
  }

  private void changeChapterNext(GameContainer gc, StateBasedGame game) {

    try {
      ChapterLoadingScreen rld = (ChapterLoadingScreen) game.getState(6);
      if (rld == null) {
        rld = new ChapterLoadingScreen();
        game.addState(rld);
      }

      nextChapterReq = false;
      // entering to reload screen
      rld.setupLoad(player);
      rld.init(gc, game);
      game.enterState(6);
      // ui.getCamera().centerAt(new Position(player.getPosition()));
    } catch (ClassCastException | GameException e) {
      changeAreaReq = false;
      Log.addSystem("game_world_change_scenario_fail-msg//fail to create reload state");
      return;
    }
  }
  /**
   * Changes active scenario to next scenario
   *
   * @param gc Slick game container
   * @param game Slick game
   * @throws GameException
   */
  private void changeScenario(Exit exit, GameContainer gc, StateBasedGame game)
      throws GameException {
    try {
      ReloadScreen rld = (ReloadScreen) game.getState(5);
      if (rld == null) {
        rld = new ReloadScreen();
        game.addState(rld);
      }

      changeAreaReq = false;
      // entering to reload screen
      rld.init(gc, game);
      rld.load(exit, this);
      game.enterState(5);
      ui.getCamera().centerAt(new Position(player.getPosition()));
    } catch (ClassCastException e) {
      changeAreaReq = false;
      Log.addSystem("game_world_change_scenario_fail-msg//fail to create reload state");
      return;
    }
  }
  /**
   * Changes current area to specified area
   *
   * @param exit Exit from current area to specified area
   * @param area Area to enter
   */
  private void changeArea(Exit exit) {
    Area area = mainArea;
    if (!exit.isToSub()) area = activeScenario.getMainArea();
    else area = activeScenario.getArea(exit.getSubAreaId());

    if (player.getCurrentArea() != null) player.getCurrentArea().getCharacters().remove(player);
    player.setArea(area);
    player.setPosition(exit.getToPos());
    area.getCharacters().add(player);
    if (area.hasMusic()) {
      gwMusic.clearPlaylists();
      area.addMusic(gwMusic);
      gwMusic.playRandomFrom("idle", 1.0f, Settings.getMusicVol());
    }
    this.area = area;
    changeAreaReq = false;
    ui.getCamera().centerAt(new Position(player.getPosition()));
  }
  /**
   * Renders only visible(thats in UI camera lens) part of specified map
   *
   * @param map Map to render
   */
  private void renderLightMap(TiledMap map, Painter g) {
    // ZOOM-AWARE tile window: at zoom z the painter transform shows
    // res/zoom world pixels on the screen, so the tile window must cover
    // camPos..camPos + res/zoom. The old code always rendered a single
    // 1600x900 window, which made zooming out reveal nothing but black
    // background ("can see only part of the map" bug).
    float zoom = ui.getCamera().getZoom();
    int camX = Math.round(ui.getCamera().getPos().x);
    int camY = Math.round(ui.getCamera().getPos().y);
    // grid-aligned world position of the first rendered tile (the tile at
    // fTile belongs at world fTile*32; drawing at the raw camera position
    // shifted the whole grid by up to 31 px)
    int fTileX = Math.floorDiv(camX, 32);
    int fTileY = Math.floorDiv(camY, 32);
    int drawX = fTileX * 32;
    int drawY = fTileY * 32;
    int tilesW = (int) Math.ceil(ui.getCamera().getSize().width / zoom / 32f) + 1;
    int tilesH = (int) Math.ceil(ui.getCamera().getSize().height / zoom / 32f) + 1;
    map.render(drawX, drawY, fTileX, fTileY, tilesW, tilesH);
  }
  /**
   * Prints screen to image and saves it in screenshots directory
   *
   * @param g Game graphics
   * @throws GameException
   * @throws IOException
   */
  private void printScreen(Painter g) throws GameException, IOException {
    File screenshotsDir = new File(Settings.SCREENSHOTS_DIR);
    if (!screenshotsDir.exists()) {
      screenshotsDir.mkdirs();
    }
    File target =
        new File(
            Settings.SCREENSHOTS_DIR
                + File.separator
                + "screenshot-"
                + System.currentTimeMillis()
                + ".png");
    Screenshot.write(target);

    Log.addSystem("Screenshot captured!");
  }
}
