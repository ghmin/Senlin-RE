/*
 * TiledMap.java
 *
 * TMX tile map wrapper backed by libGDX TmxMapLoader
 * (com.badlogic.gdx.maps.tiled.TiledMap).
 * Replaces org.newdawn.slick.tiled.TiledMap with the method surface used
 * by the game: getTileId (collision layers), render (tile range drawing)
 * and map size accessors.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import pl.isangeles.senlin.util.Fs;

/** TMX tile map, libGDX implementation with Slick2D API surface. */
public class TiledMap {
  private final com.badlogic.gdx.maps.tiled.TiledMap map;
  private final int tileWidth;
  private final int tileHeight;
  private final int width;
  private final int height;

  /**
   * Loads TMX map from path (relative to working directory or assets root).
   *
   * @param path Path to .tmx file (as passed by ScenarioParser)
   * @throws GameException On load failure
   */
  public TiledMap(String path) throws GameException {
    java.io.File mapFile = Fs.internal(path);
    if (!mapFile.exists()) {
      throw new GameException("Map not found: " + path);
    }
    // IMPORTANT: load with flipY = false. libGDX's TmxMapLoader defaults to
    // flipY = true, which stores every tile layer Y-UP (TMX row r goes to
    // layer row height-1-r, see BaseTmxMapLoader.loadLayer). This renderer
    // (like the original Slick2D one) treats layer row 0 as the TOP row of
    // the map, so the default flip made the WHOLE map render vertically
    // mirrored: trees upside down at mirrored positions and every multi-row
    // structure (tents, buildings) exploded into disconnected horizontal
    // bands - the "broken tile stitching" bug. flipY = false keeps TMX row
    // order, which is also what the Slick original and all collision logic
    // (getTileId) expect.
    TmxMapLoader.Parameters params = new TmxMapLoader.Parameters();
    params.flipY = false;
    this.map = new TmxMapLoader().load(mapFile.getAbsolutePath(), params);
    this.tileWidth = intProperty("tilewidth", 32);
    this.tileHeight = intProperty("tileheight", 32);
    this.width = intProperty("width", 0);
    this.height = intProperty("height", 0);
    // flip all tile regions for the y-down camera (same normalization as TextureLoader)
    // and force NEAREST filtering (libGDX TmxMapLoader defaults to Linear, which
    // blurs the pixel-art tiles when the world is drawn at the resolution scale)
    for (com.badlogic.gdx.maps.tiled.TiledMapTileSet tileSet : map.getTileSets()) {
      for (com.badlogic.gdx.maps.tiled.TiledMapTile tile : tileSet) {
        if (tile.getTextureRegion() != null) {
          tile.getTextureRegion().flip(false, true);
          tile.getTextureRegion()
              .getTexture()
              .setFilter(
                  com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest,
                  com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest);
        }
      }
    }
  }

  /**
   * Reads integer property from map properties with fallback.
   *
   * @param key Property key
   * @param defaultValue Fallback value
   * @return Property value or default
   */
  private int intProperty(String key, int defaultValue) {
    Object value = map.getProperties().get(key);
    if (value instanceof Number) {
      return ((Number) value).intValue();
    }
    return defaultValue;
  }

  /**
   * Returns internal libGDX map.
   *
   * @return libGDX tiled map
   */
  public com.badlogic.gdx.maps.tiled.TiledMap getGdxMap() {
    return map;
  }

  /**
   * Returns tile width in pixels.
   *
   * @return Tile width
   */
  public int getTileWidth() {
    return tileWidth;
  }

  /**
   * Returns tile height in pixels.
   *
   * @return Tile height
   */
  public int getTileHeight() {
    return tileHeight;
  }

  /**
   * Returns map width in tiles.
   *
   * @return Map width
   */
  public int getWidth() {
    return width;
  }

  /**
   * Returns map height in tiles.
   *
   * @return Map height
   */
  public int getHeight() {
    return height;
  }

  /**
   * Returns tile id on given layer (0 = empty), mirrors slick TiledMap.getTileId.
   * Used by collision checks on layers 2-6.
   *
   * @param x Tile position on x axis
   * @param y Tile position on y axis
   * @param layer Layer index
   * @return Tile id or 0 if tile is empty
   */
  public int getTileId(int x, int y, int layer) {
    MapLayer mapLayer = map.getLayers().get(layer);
    if (mapLayer instanceof TiledMapTileLayer) {
      TiledMapTileLayer tileLayer = (TiledMapTileLayer) mapLayer;
      TiledMapTileLayer.Cell cell = tileLayer.getCell(x, y);
      if (cell != null && cell.getTile() != null) {
        return cell.getTile().getId();
      }
    }
    return 0;
  }

  /**
   * Renders whole map at given screen position.
   *
   * @param screenX Screen position on x axis
   * @param screenY Screen position on y axis
   */
  public void render(int screenX, int screenY) {
    render(screenX, screenY, 0, 0, width, height);
  }

  /**
   * Renders tile range at given screen position, mirrors slick
   * TiledMap.render(x, y, tileX, tileY, width, height).
   *
   * @param screenX Screen position on x axis
   * @param screenY Screen position on y axis
   * @param tileX First rendered tile on x axis
   * @param tileY First rendered tile on y axis
   * @param widthInTiles Number of tiles to render on x axis
   * @param heightInTiles Number of tiles to render on y axis
   */
  public void render(
      int screenX, int screenY, int tileX, int tileY, int widthInTiles, int heightInTiles) {
    Painter painter = Painter.active();
    for (int layerIndex = 0; layerIndex < map.getLayers().getCount(); layerIndex++) {
      MapLayer mapLayer = map.getLayers().get(layerIndex);
      if (!(mapLayer instanceof TiledMapTileLayer)) {
        continue;
      }
      TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;
      if (!layer.isVisible()) {
        continue;
      }
      int layerWidth = layer.getWidth();
      int layerHeight = layer.getHeight();
      for (int ty = tileY; ty < tileY + heightInTiles; ty++) {
        if (ty < 0 || ty >= layerHeight) {
          continue;
        }
        for (int tx = tileX; tx < tileX + widthInTiles; tx++) {
          if (tx < 0 || tx >= layerWidth) {
            continue;
          }
          TiledMapTileLayer.Cell cell = layer.getCell(tx, ty);
          if (cell == null || cell.getTile() == null) {
            continue;
          }
          com.badlogic.gdx.graphics.g2d.TextureRegion region = cell.getTile().getTextureRegion();
          float drawX = screenX + (tx - tileX) * (float) tileWidth;
          float drawY = screenY + (ty - tileY) * (float) tileHeight;
          painter.drawRegion(region, drawX, drawY, tileWidth, tileHeight, null);
        }
      }
    }
  }
}
