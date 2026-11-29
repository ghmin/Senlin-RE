/*
 * SpriteSheet.java
 *
 * Spritesheet splitter backed by libGDX TextureRegion.
 * Replaces org.newdawn.slick.SpriteSheet with the method surface used by
 * SimpleAnim/AnimObject (getSubImage).
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.engine;

/** Spritesheet tile accessor, libGDX implementation. */
public class SpriteSheet {
  private final com.badlogic.gdx.graphics.g2d.TextureRegion sheet;
  private final int tileWidth;
  private final int tileHeight;

  /**
   * Creates spritesheet from image.
   *
   * @param image Sheet image
   * @param tileWidth Tile width
   * @param tileHeight Tile height
   */
  public SpriteSheet(Image image, int tileWidth, int tileHeight) {
    this.sheet = image.getRegion();
    this.tileWidth = tileWidth;
    this.tileHeight = tileHeight;
  }

  /**
   * Returns tile at given grid position (Slick SpriteSheet.getSprite mirror).
   *
   * @param x Tile column
   * @param y Tile row
   * @return Tile image
   */
  public Image getSprite(int x, int y) {
    return tileAt(x, y);
  }

  /**
   * Returns tile at given grid position.
   *
   * @param x Tile column
   * @param y Tile row
   * @return Tile image
   */
  public Image getSubImage(int x, int y) {
    return tileAt(x, y);
  }

  /**
   * Returns tile region at given grid position.
   *
   * @param x Tile column
   * @param y Tile row
   * @return Tile image
   */
  private Image tileAt(int x, int y) {
    int tilesX = sheet.getRegionWidth() / tileWidth;
    int tilesY = sheet.getRegionHeight() / tileHeight;
    x = Math.floorMod(x, Math.max(1, tilesX));
    y = Math.floorMod(y, Math.max(1, tilesY));
    // IMPORTANT: slice in IMAGE SPACE of the underlying texture.
    // The sheet region was flipY-ed at load time (TextureLoader.flip, y-down
    // painter parity). For a flipY region getRegionY() returns round(v*texH),
    // i.e. the BOTTOM edge in image space (= texH for a full-image region),
    // NOT the top edge — offsetting tiles by it pushed every frame outside
    // the texture (v >= 1.0) and CLAMP_TO_EDGE then sampled the transparent
    // bottom row of the sheet, which made ALL characters/mobs/effects
    // invisible while their name labels (drawn separately) stayed visible.
    // min(u,u2)/min(v,v2) is invariant under flip and always yields the
    // image-space top-left corner of the sheet.
    com.badlogic.gdx.graphics.Texture tex = sheet.getTexture();
    int sheetX = Math.round(Math.min(sheet.getU(), sheet.getU2()) * tex.getWidth());
    int sheetY = Math.round(Math.min(sheet.getV(), sheet.getV2()) * tex.getHeight());
    com.badlogic.gdx.graphics.g2d.TextureRegion region =
        new com.badlogic.gdx.graphics.g2d.TextureRegion(
            tex, sheetX + x * tileWidth, sheetY + y * tileHeight, tileWidth, tileHeight);
    // engine convention: flipY so the tile draws upright under the y-down painter
    return new Image(TextureLoader.flip(region));
  }

  /**
   * Returns tile count on x axis.
   *
   * @return Horizontal tile count
   */
  public int getHorizontalCount() {
    return sheet.getRegionWidth() / tileWidth;
  }

  /**
   * Returns tile count on y axis.
   *
   * @return Vertical tile count
   */
  public int getVerticalCount() {
    return sheet.getRegionHeight() / tileHeight;
  }
}
