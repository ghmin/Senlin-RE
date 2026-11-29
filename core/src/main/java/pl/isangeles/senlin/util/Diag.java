/*
 * Diag.java
 *
 * Black-screen diagnostic toolkit: texture integrity, UI element
 * visibility/position/size sanity, projection matrix audit and
 * automatic frame-buffer snapshots.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package pl.isangeles.senlin.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * Rendering diagnostics. Every check logs a single DIAG line; the whole
 * toolkit can be muted by {@link #ON} = false after the investigation.
 */
public final class Diag {
  /** Master switch, set false to silence all diagnostics. */
  public static boolean ON = true;
  /** DIAG: skip the vis-ui stage render (bisection switch). */
  public static boolean skipStage;
  /** Frame at which the automatic framebuffer snapshot is taken. */
  public static int SHOT_AT_FRAME = 5;
  /** Directory for snapshots (absolute path, empty = working directory). */
  public static String shotDir = "";

  private static int frameNo = 0;
  private static boolean shotSaved = false;
  private static boolean projAudited = false;

  // ---- autopilot script (UI-flow reproduction without real mouse) ----
  private static final java.util.SortedMap<Integer, java.util.List<Runnable>> script =
      new java.util.TreeMap<>();
  // ---- batch color watcher: logs color only when it changes ----
  private static com.badlogic.gdx.graphics.g2d.Batch watchedBatch;
  private static float lastR = -1f, lastG = -1f, lastB = -1f, lastA = -1f;

  private Diag() {}

  /** Registers an autopilot action executed at the start of given frame. */
  public static void at(int frame, Runnable action) {
    script.computeIfAbsent(frame, k -> new java.util.ArrayList<>()).add(action);
  }

  /** Registers the batch for per-frame color monitoring. */
  public static void watchBatch(com.badlogic.gdx.graphics.g2d.Batch batch) {
    watchedBatch = batch;
  }

  /** Manual tagged framebuffer snapshot (autopilot evidence). */
  public static void shot(String tag) {
    if (!ON) return;
    try {
      int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
      Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0, w, h);
      Pixmap out = new Pixmap(w, h, pm.getFormat());
      for (int y = 0; y < h; y++)
        for (int x = 0; x < w; x++) out.drawPixel(x, y, pm.getPixel(x, h - 1 - y));
      String name = "/tmp/senlin-shot-" + tag + ".png";
      if (!shotDir.isEmpty()) name = shotDir + "/senlin-shot-" + tag + ".png";
      FileHandle fh = Gdx.files.absolute(name);
      PixmapIO.writePNG(fh, (Pixmap) out);
      Gdx.app.log("DIAG", ">>> shot [" + tag + "] saved: " + fh.path());
    } catch (Throwable t) {
      Gdx.app.error("DIAG", "shot [" + tag + "] failed", t);
    }
  }

  /** [A] Call once at the end of engine create(): GL context + window size. */
  public static void context(String tag) {
    if (!ON) return;
    Gdx.app.log(
        "DIAG",
        tag
            + " | vendor="
            + Gdx.gl.glGetString(GL20.GL_VENDOR)
            + " renderer="
            + Gdx.gl.glGetString(GL20.GL_RENDERER)
            + " gl="
            + Gdx.gl.glGetString(GL20.GL_VERSION)
            + " | window "
            + Gdx.graphics.getWidth()
            + "x"
            + Gdx.graphics.getHeight());
  }

  /** [B] Texture integrity: null / zero size / unmanaged. */
  public static void tex(String tag, Texture t) {
    if (!ON) return;
    if (t == null) {
      Gdx.app.error("DIAG", tag + " | texture = NULL  << load failed");
      return;
    }
    String flag = (t.getWidth() == 0 || t.getHeight() == 0) ? "  << ZERO-SIZE!" : "";
    Gdx.app.log(
        "DIAG", tag + " | tex " + t.getWidth() + "x" + t.getHeight() + " managed=" + t.isManaged() + flag);
  }

  /** [C] UI element state: visible / x / y / w / h with out-of-screen detection. */
  public static void ui(String tag, boolean visible, float x, float y, float w, float h) {
    if (!ON) return;
    int W = Gdx.graphics.getWidth(), H = Gdx.graphics.getHeight();
    StringBuilder sb = new StringBuilder(tag);
    sb.append(" | visible=")
        .append(visible)
        .append(" pos=(")
        .append(x)
        .append(",")
        .append(y)
        .append(")")
        .append(" size=")
        .append(w)
        .append("x")
        .append(h);
    if (w <= 0 || h <= 0) sb.append("  << ZERO-SIZE, cannot be displayed");
    if (x + w <= 0 || y + h <= 0 || x >= W || y >= H)
      sb.append("  << COMPLETELY OUT OF WINDOW (").append(W).append("x").append(H).append(")");
    else if (x < 0 || y < 0 || x + w > W || y + h > H)
      sb.append("  << partially out of window (").append(W).append("x").append(H).append(")");
    Gdx.app.log("DIAG", sb.toString());
  }

  private static final java.util.Set<String> onceTags = java.util.concurrent.ConcurrentHashMap.newKeySet();

  /** [C2] Same check as {@link #ui} but logs each tag only once (per-frame spam filter). */
  public static void uiOnce(String tag, boolean visible, float x, float y, float w, float h) {
    if (!ON) return;
    if (onceTags.add(tag)) ui(tag, visible, x, y, w, h);
  }

  /**
   * [D] Projection audit: verifies the batch projection matrix actually maps
   * a design-resolution point back into the visible window. Logs once.
   */
  public static void auditProjection(String tag, Matrix4 projection, int designW, int designH) {
    if (!ON || projAudited) return;
    projAudited = true;
    int W = Gdx.graphics.getWidth(), H = Gdx.graphics.getHeight();
    // corners of the design-resolution space
    Vector3 c00 = new Vector3(0, 0, 0).mul(projection);
    Vector3 c11 = new Vector3(designW, designH, 0).mul(projection);
    Vector3 mid = new Vector3(designW / 2f, designH / 2f, 0).mul(projection);
    Gdx.app.log(
        "DIAG",
        tag
            + " | design "
            + designW
            + "x"
            + designH
            + " -> clip corners ("
            + fmt(c00.x)
            + ","
            + fmt(c00.y)
            + ")-("
            + fmt(c11.x)
            + ","
            + fmt(c11.y)
            + ") center ("
            + fmt(mid.x)
            + ","
            + fmt(mid.y)
            + ") | window "
            + W
            + "x"
            + H);
    boolean bad =
        Math.abs(c00.x) > 1.05f
            || Math.abs(c00.y) > 1.05f
            || Math.abs(c11.x) > 1.05f
            || Math.abs(c11.y) > 1.05f
            || Math.abs(mid.x) > 1.05f
            || Math.abs(mid.y) > 1.05f;
    if (bad) Gdx.app.error("DIAG", tag + " | PROJECTION BROKEN: design space maps outside clip volume");
    else Gdx.app.log("DIAG", tag + " | projection OK: design space covers full window");
  }

  /** [E] Batch state: begin/end pairing. */
  public static void batch(String tag, SpriteBatch batch) {
    if (!ON) return;
    Gdx.app.log("DIAG", tag + " | batch.isDrawing=" + batch.isDrawing());
  }

  /** [G] Wraps a suspicious loading block: full stack trace instead of silence. */
  public static void guard(String tag, Runnable r) {
    if (!ON) {
      r.run();
      return;
    }
    try {
      r.run();
    } catch (Throwable t) {
      Gdx.app.error("DIAG", tag + " | FAILED", t);
    }
  }

  /** [F] Call at the top of every frame: frame counter + script + batch color watch. */
  public static void frame() {
    if (!ON) return;
    frameNo++;
    java.util.List<Runnable> actions = script.get(frameNo);
    if (actions != null) {
      for (Runnable action : actions) {
        try {
          action.run();
        } catch (Throwable t) {
          Gdx.app.error("DIAG", "autopilot action @frame " + frameNo + " failed", t);
        }
      }
    }
    if (watchedBatch != null) {
      com.badlogic.gdx.graphics.Color c = watchedBatch.getColor();
      if (Math.abs(c.r - lastR) > 0.004f
          || Math.abs(c.g - lastG) > 0.004f
          || Math.abs(c.b - lastB) > 0.004f
          || Math.abs(c.a - lastA) > 0.004f) {
        Gdx.app.log(
            "DIAG",
            "batchColor @frame "
                + frameNo
                + " changed to ("
                + fmt(c.r)
                + ","
                + fmt(c.g)
                + ","
                + fmt(c.b)
                + ","
                + fmt(c.a)
                + ")");
        lastR = c.r;
        lastG = c.g;
        lastB = c.b;
        lastA = c.a;
      }
    }
    if (!shotSaved && frameNo >= SHOT_AT_FRAME) {
      saveShot();
      shotSaved = true;
    }
  }

  /**
   * Framebuffer snapshot: what OpenGL actually rendered, independent of the
   * window compositor (the gold-standard visual check).
   */
  private static void saveShot() {
    try {
      int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
      Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0, w, h);
      Pixmap out = new Pixmap(w, h, pm.getFormat());
      for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.drawPixel(x, y, pm.getPixel(x, h - 1 - y));
      String name = "/tmp/senlin-diag-frame-" + frameNo + ".png";
      if (!shotDir.isEmpty()) name = shotDir + "/senlin-diag-frame-" + frameNo + ".png";
      FileHandle fh = Gdx.files.absolute(name);
      PixmapIO.writePNG(fh, (Pixmap) out);
      Gdx.app.log("DIAG", ">>> framebuffer snapshot saved (actual render result): " + fh.path());
    } catch (Throwable t) {
      Gdx.app.error("DIAG", "snapshot failed", t);
    }
  }

  private static String fmt(float v) {
    return String.format("%.3f", v);
  }

  /** Probe helper: true only the first time per tag (probe gate, no logging). */
  public static boolean uiOnceProbe(String tag) {
    return ON && onceTags.add(tag);
  }

  /** Probe helper: raw log line. */
  public static void raw(String msg) {
    if (!ON) return;
    Gdx.app.log("DIAG", msg);
  }
}
