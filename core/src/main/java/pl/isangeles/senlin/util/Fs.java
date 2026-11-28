/*
 * Fs.java
 *
 * File system locator for game resources.
 * assets/ 目录在开发期为 classpath 资源目录、发布期位于程序目录,
 * 本工具统一把资源路径解析为真实文件, 供 ZipFile 等旧式 I/O 继续使用。
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.util;

import com.badlogic.gdx.Gdx;
import java.io.File;

/**
 * Resolves paths of bundled game assets (read-only) and of user files
 * (game.conf, savegames, written relative to working directory).
 */
public final class Fs {
  /** Directory holding bundled game data. */
  public static final String DATA_DIR = "data";

  private Fs() {}

  /**
   * Resolves read-only file inside bundled data directory.
   *
   * @param path Path relative to data/ directory
   * @return Real file handle for the resource
   */
  public static File data(String path) {
    return internal(DATA_DIR + File.separator + path);
  }

  /**
   * Resolves read-only file inside bundled assets root.
   *
   * @param path Path relative to assets root (may contain subdirectories)
   * @return Real file handle for the resource
   */
  public static File internal(String path) {
    if (Gdx.app != null) {
      File resolved = Gdx.files.internal(path).file();
      if (resolved.exists()) {
        return resolved;
      }
    }
    // fallback: working directory relative path (headless tools, tests)
    return new File(path);
  }

  /**
   * Resolves writable file in the working directory (game.conf, savegames).
   *
   * @param path Path relative to working directory
   * @return Real file handle
   */
  public static File local(String path) {
    if (Gdx.app != null) {
      return Gdx.files.local(path).file();
    }
    return new File(path);
  }
}
