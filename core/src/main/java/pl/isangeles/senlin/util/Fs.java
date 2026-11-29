/*
 * Fs.java
 *
 * File system locator for game resources.
 * assets/ 目录是唯一的只读资源根: 开发期为运行工作目录(classpath 资源目录),
 * 发布期位于程序根目录下。本工具统一把资源路径解析为真实文件,
 * 供 Scanner/ZipFile/DocumentBuilder 等旧式 I/O 继续使用。
 *
 * 路径规则:
 *   - 资源路径一律相对 assets 根目录, 例如 "lang/english/ui.lang"、
 *     "modules/arena/skills/effects.base"、"graphic/ui/slot.png"、"audio/music/mainTheme.ogg"
 *   - 可写文件(game.conf、savegames、screenshots)相对运行工作目录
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
 * Resolves paths of bundled game assets (read-only, under assets/) and of user
 * files (game.conf, savegames, written relative to working directory).
 */
public final class Fs {
  /**
   * Legacy constant. The old "data/" prefix is retired: assets root itself
   * replaces data/, so every former "data/xxx" path becomes just "xxx".
   * Kept as empty string for source compatibility.
   */
  public static final String DATA_DIR = "";

  /** Directory holding bundled modules inside assets/. */
  public static final String MODULES_DIR = "modules";

  private Fs() {}

  /**
   * Resolves read-only resource relative to assets root.
   * Legacy alias kept for callers that used Fs.data("font/SIMSUN.ttf") etc.
   *
   * @param path Path relative to assets root (no "data/" prefix anymore)
   * @return Real file handle for the resource
   */
  public static File data(String path) {
    return internal(path);
  }

  /**
   * Resolves read-only module resource: assets/modules/[path].
   *
   * @param path Path relative to modules directory
   * @return Real file handle for the resource
   */
  public static File module(String path) {
    return internal(MODULES_DIR + File.separator + path);
  }

  /**
   * Resolves read-only resource inside bundled assets root. Resolution order:
   * <ol>
   *   <li>{@link Gdx#files Gdx.files.internal} (dev run: working dir = assets/;
   *       distributed jar: classpath)</li>
   *   <li>{@code assets/<path>} next to working directory (installed layout)</li>
   *   <li>{@code <path>} relative to working directory (headless tools, tests)</li>
   * </ol>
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
    // installed layout: assets/ sits next to the launcher working directory
    File installed = new File("assets" + File.separator + path);
    if (installed.exists()) {
      return installed;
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
