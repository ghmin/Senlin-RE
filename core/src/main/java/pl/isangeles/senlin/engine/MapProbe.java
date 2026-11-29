/*
 * MapProbe.java
 *
 * Standalone diagnostic: renders a TMX map through the exact game
 * rendering path (engine.TiledMap + y-down camera + Painter batch) into a
 * framebuffer snapshot, so the tile stitching can be verified without
 * walking the player anywhere. Compare against a reference render of the
 * same TMX (see scripts/render_tmx_reference.py).
 *
 * Lives in pl.isangeles.senlin.engine (split package) to reach the
 * package-private Painter.setActive.
 *
 * Usage (cwd must be the assets directory):
 *   java -cp <game classpath> pl.isangeles.senlin.engine.MapProbe <map.tmx> <out.png>
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MapProbe {
  private static String mapPath;
  private static String outPath;

  public static void main(String[] args) {
    mapPath =
        args.length > 0
            ? args[0]
            : "modules/arena/chapters/prologue/area/maps/arenaForest01.tmx";
    outPath = args.length > 1 ? args[1] : "/tmp/map-probe.png";

    // framebuffer must exactly match the camera viewport, otherwise the map
    // render is rescaled and every pixel comparison is distorted
    int[] size = readMapSize(mapPath);

    Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
    cfg.setWindowedMode(size[0], size[1]);
    cfg.setInitialVisible(false); // hidden window, still renders offscreen
    cfg.setTitle("map-probe");

    new Lwjgl3Application(
        new ApplicationAdapter() {
          SpriteBatch batch;
          OrthographicCamera camera;
          TiledMap map;
          Painter painter;
          int frame = 0;
          int mapW, mapH;

          @Override
          public void create() {
            try {
              map = new TiledMap(mapPath);
            } catch (Exception e) {
              throw new RuntimeException("probe map load failed: " + mapPath, e);
            }
            mapW = map.getWidth() * map.getTileWidth();
            mapH = map.getHeight() * map.getTileHeight();
            batch = new SpriteBatch();
            camera = new OrthographicCamera();
            camera.setToOrtho(true, mapW, mapH); // same y-down camera the game uses
            painter = new Painter(batch, camera, mapW, mapH);
            System.out.println(
                "PROBE map "
                    + map.getWidth()
                    + "x"
                    + map.getHeight()
                    + " tiles -> "
                    + mapW
                    + "x"
                    + mapH
                    + " px");
            dumpLayers();
            dumpCells();
          }

          /** Dumps every layer: type, visibility, non-empty cell count. */
          private void dumpLayers() {
            System.out.println("PROBE layers:");
            for (com.badlogic.gdx.maps.MapLayer l : map.getGdxMap().getLayers()) {
              String info =
                  "  layer '"
                      + l.getName()
                      + "' "
                      + l.getClass().getSimpleName()
                      + " visible="
                      + l.isVisible();
              if (l instanceof com.badlogic.gdx.maps.tiled.TiledMapTileLayer) {
                com.badlogic.gdx.maps.tiled.TiledMapTileLayer tl =
                    (com.badlogic.gdx.maps.tiled.TiledMapTileLayer) l;
                int nonEmpty = 0;
                for (int y = 0; y < tl.getHeight(); y++)
                  for (int x = 0; x < tl.getWidth(); x++) {
                    com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell c = tl.getCell(x, y);
                    if (c != null && c.getTile() != null) nonEmpty++;
                  }
                info +=
                    " cells="
                        + tl.getWidth()
                        + "x"
                        + tl.getHeight()
                        + " nonEmpty="
                        + nonEmpty;
              }
              System.out.println(info);
            }
          }

          /** Dumps tile id + texture-space region of sample cells. */
          private void dumpCells() {
            com.badlogic.gdx.maps.tiled.TiledMapTileLayer buildings =
                (com.badlogic.gdx.maps.tiled.TiledMapTileLayer)
                    map.getGdxMap().getLayers().get("buildings");
            if (buildings == null) {
              System.out.println("PROBE dump: no 'buildings' layer");
              return;
            }
            int[][] cells = {{40, 0}, {40, 1}, {40, 69}, {41, 69}, {42, 69}};
            for (int[] c : cells) {
              com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell cell =
                  buildings.getCell(c[0], c[1]);
              if (cell == null || cell.getTile() == null) {
                System.out.println("PROBE dump (" + c[0] + "," + c[1] + ") = EMPTY");
                continue;
              }
              com.badlogic.gdx.graphics.g2d.TextureRegion r = cell.getTile().getTextureRegion();
              System.out.println(
                  "PROBE dump ("
                      + c[0]
                      + ","
                      + c[1]
                      + ") tileId="
                      + cell.getTile().getId()
                      + " regionPx=(x="
                      + r.getRegionX()
                      + ",y="
                      + r.getRegionY()
                      + ") u="
                      + r.getU()
                      + " v="
                      + r.getV()
                      + " u2="
                      + r.getU2()
                      + " v2="
                      + r.getV2()
                      + " tex="
                      + r.getTexture().getWidth()
                      + "x"
                      + r.getTexture().getHeight()
                      + " flipY="
                      + r.isFlipY());
            }
          }

          @Override
          public void render() {
            frame++;
            if (frame != 1) return;
            Gdx.gl.glClearColor(1f, 0f, 1f, 1f); // magenta = nothing drawn
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
            Painter.setActive(painter);
            painter.beginFrame();
            map.render(0, 0);
            painter.endFrame();
            Painter.setActive(null);
            // dump framebuffer, flip y so the PNG matches the y-down map space
            Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0, mapW, mapH);
            Pixmap out = new Pixmap(mapW, mapH, pm.getFormat());
            for (int y = 0; y < mapH; y++)
              for (int x = 0; x < mapW; x++) out.drawPixel(x, y, pm.getPixel(x, mapH - 1 - y));
            PixmapIO.writePNG(Gdx.files.absolute(outPath), out);
            System.out.println("PROBE saved " + outPath);
            Gdx.app.exit();
          }
        },
        cfg);
  }

  /** Parses the TMX header for tilewidth/tileheight/width/height. */
  private static int[] readMapSize(String path) {
    try {
      String xml =
          new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path)), "UTF-8");
      Matcher m =
          Pattern.compile("width=\"(\\d+)\" height=\"(\\d+)\" tilewidth=\"(\\d+)\" tileheight=\"(\\d+)\"")
              .matcher(xml);
      if (m.find()) {
        int mw = Integer.parseInt(m.group(1));
        int mh = Integer.parseInt(m.group(2));
        int tw = Integer.parseInt(m.group(3));
        int th = Integer.parseInt(m.group(4));
        return new int[] {mw * tw, mh * th};
      }
    } catch (Exception e) {
      throw new RuntimeException("cannot read map size: " + path, e);
    }
    throw new RuntimeException("map header not found: " + path);
  }
}
