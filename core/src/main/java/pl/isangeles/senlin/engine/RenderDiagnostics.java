//package pl.isangeles.senlin.engine;
//
//import com.badlogic.gdx.Gdx;
//import com.badlogic.gdx.graphics.g2d.BitmapFont;
//import com.badlogic.gdx.graphics.g2d.GlyphLayout;
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * 临时渲染诊断层：不加载任何游戏素材，只使用纯色矩形和内置字体。
// * 用来把“素材问题”和“Painter/相机/窗口渲染链路问题”明确分开。
// */
//public final class RenderDiagnostics {
//  private static final boolean ENABLED = true;
//  private static final List<String> events = new ArrayList<>();
//  private static BitmapFont overlayFont;
//  private static boolean fontMissingLogged;
//  private static long frame;
//  private static int lastWindowWidth = -1;
//  private static int lastWindowHeight = -1;
//  private static int lastScreenWidth = -1;
//  private static int lastScreenHeight = -1;
//
//  private RenderDiagnostics() {}
//
//  public static boolean isEnabled() {
//    return ENABLED;
//  }
//
//  public static void beginFrame(Painter painter) {
//    if (!ENABLED || painter == null) return;
//    frame++;
//    int windowWidth = Gdx.graphics.getWidth();
//    int windowHeight = Gdx.graphics.getHeight();
//    if (windowWidth != lastWindowWidth || windowHeight != lastWindowHeight) {
//      record("窗口尺寸变化：" + lastWindowWidth + "x" + lastWindowHeight + " → " + windowWidth + "x" + windowHeight);
//      lastWindowWidth = windowWidth;
//      lastWindowHeight = windowHeight;
//    }
//    int screenWidth = painter.getWidth();
//    int screenHeight = painter.getHeight();
//    if (screenWidth != lastScreenWidth || screenHeight != lastScreenHeight) {
//      record("设计视口变化：" + lastScreenWidth + "x" + lastScreenHeight + " → " + screenWidth + "x" + screenHeight);
//      lastScreenWidth = screenWidth;
//      lastScreenHeight = screenHeight;
//    }
//    if (frame == 1 || frame == 10 || frame == 60) {
//      record("开始第 " + frame + " 帧，窗口=" + windowWidth + "x" + windowHeight
//          + "，设计视口=" + screenWidth + "x" + screenHeight
//          + "，GL=" + Gdx.gl.glGetString(Gdx.gl.GL_VERSION)
//          + "，前景FPS=" + Gdx.graphics.getFramesPerSecond());
//    }
//  }
//
//  public static void record(String message) {
//    if (!ENABLED) return;
//    String text = "[渲染诊断 #" + frame + "] " + message;
//    synchronized (events) {
//      events.add(text);
//    }
//    Gdx.app.log("RenderDiag", text);
//  }
//
//  public static void drawOverlay(Painter painter) {
//    if (!ENABLED || painter == null) return;
//    try {
//      float w = painter.getWidth();
//      float h = painter.getHeight();
//      // 边框故意留在屏幕内，避免把线宽本身算到可见区域之外。
//      painter.drawSolidRect(8, 8, w - 16, 8, new Color(0f, 1f, 1f, 0.9f));
//      painter.drawSolidRect(8, h - 16, w - 16, 8, new Color(0f, 1f, 1f, 0.9f));
//      painter.drawSolidRect(8, 8, 8, h - 16, new Color(0f, 1f, 1f, 0.9f));
//      painter.drawSolidRect(w - 16, 8, 8, h - 16, new Color(0f, 1f, 1f, 0.9f));
//      // 四个角使用不同颜色，可立即发现纹理上下/左右翻转。
//      painter.drawSolidRect(24, 24, 160, 90, new Color(1f, 0f, 1f, 0.95f));
//      painter.drawSolidRect(w - 184, 24, 160, 90, new Color(1f, 1f, 0f, 0.95f));
//      painter.drawSolidRect(24, h - 114, 160, 90, new Color(0f, 1f, 0f, 0.95f));
//      painter.drawSolidRect(w - 184, h - 114, 160, 90, new Color(1f, 0.35f, 0f, 0.95f));
//      painter.drawSolidRect(w / 2 - 100, h / 2 - 4, 200, 8, new Color(1f, 1f, 1f, 0.95f));
//      painter.drawSolidRect(w / 2 - 4, h / 2 - 100, 8, 200, new Color(1f, 1f, 1f, 0.95f));
//      if (overlayFont == null) overlayFont = new BitmapFont();
//      if (overlayFont != null) {
//        overlayFont.setColor(1f, 1f, 0f, 1f);
//        String text = "RENDER DIAG  " + w + "x" + h
//            + "\nwindow " + Gdx.graphics.getWidth() + "x" + Gdx.graphics.getHeight()
//            + "\nframe " + frame + ",  draws 7 rects + text";
//        overlayFont.draw(painter.getBatch(), text, 28, 38);
//      } else if (!fontMissingLogged) {
//        fontMissingLogged = true;
//        record("内置诊断字体创建失败；纯色矩形仍然有效");
//      }
//      if (frame == 1) {
//        Gdx.app.log("RenderDiag", "[渲染诊断 #1] 已绘制覆盖层：青色边框、四角色块、白色准星、黄色文字；仍纯黑则排查Painter以下及窗口呈现层。");
//      }
//    } catch (Throwable e) {
//      // 诊断代码不应该中断游戏渲染；异常必须留下完整上下文。
//      Gdx.app.error("RenderDiag", "绘制诊断覆盖层失败", e);
//    }
//  }
//
//  public static void drawElementBox(Painter painter, String name, float x, float y, float width, float height, boolean valid) {
//    if (!ENABLED || painter == null) return;
//    float safeWidth = Float.isFinite(width) ? Math.max(0f, width) : 0f;
//    float safeHeight = Float.isFinite(height) ? Math.max(0f, height) : 0f;
//    painter.drawRect(x, y, safeWidth, safeHeight, valid ? new Color(0f, 1f, 0f, 0.9f) : new Color(1f, 0f, 0f, 0.95f));
//    if (overlayFont != null) {
//      overlayFont.setColor(valid ? 0f : 1f, 1f, 0f, 1f);
//      overlayFont.draw(painter.getBatch(), name, x, Math.max(12f, y - 4f));
//    }
//  }
//
//  public static String recentEvents() {
//    synchronized (events) {
//      return String.join(" | ", events);
//    }
//  }
//}
