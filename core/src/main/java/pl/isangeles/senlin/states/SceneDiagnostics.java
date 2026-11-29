//package pl.isangeles.senlin.states;
//
//import com.badlogic.gdx.Gdx;
//import com.badlogic.gdx.graphics.Texture;
//import com.badlogic.gdx.graphics.g2d.BitmapFont;
//import com.badlogic.gdx.graphics.g2d.TextureRegion;
//import java.util.LinkedHashMap;
//import java.util.Map;
//import pl.isangeles.senlin.engine.Image;
//import pl.isangeles.senlin.engine.Painter;
//import pl.isangeles.senlin.engine.RenderDiagnostics;
//import pl.isangeles.senlin.engine.TextFont;
//import pl.isangeles.senlin.util.Coords;
//
///** 主菜单素材和元素诊断：只观察、不修改原有绘制逻辑。 */
//final class SceneDiagnostics {
//  private static final boolean ENABLED = true;
//  /** 持续模式下每 60 帧汇总一次；首 10 帧则逐帧记录。 */
//  private static final long REPEAT_INTERVAL_FRAMES = 60;
//  private static final long INITIAL_VERBOSE_FRAMES = 10;
//  private static final float DESIGN_REFERENCE_WIDTH = 1920f;
//  private static final float DESIGN_REFERENCE_HEIGHT = 1080f;
//
//  private long frame;
//  private boolean initialized;
//  private long lastReportFrame = -1;
//
//  static boolean isEnabled() {
//    return ENABLED;
//  }
//
//  void logInitialization(String stateName) {
//    if (!ENABLED) return;
//    RenderDiagnostics.record("状态初始化完成：" + stateName
//        + "；当前工作目录=" + System.getProperty("user.dir")
//        + "；Java=" + System.getProperty("java.version")
//        + "；OS=" + System.getProperty("os.name") + " " + System.getProperty("os.arch"));
//  }
//
//  void logImage(String owner, String resource, Image image) {
//    if (!ENABLED || initialized) return;
//    if (image == null) {
//      RenderDiagnostics.record(owner + " 素材对象为空，资源标识=" + resource);
//      return;
//    }
//    TextureRegion region = image.getTextureRegion();
//    if (region == null) {
//      RenderDiagnostics.record(owner + " 纹理区域为空，资源标识=" + resource);
//      return;
//    }
//    Texture texture = region.getTexture();
//    RenderDiagnostics.record(owner + " 资源标识=" + resource
//        + "，纹理=" + (texture != null ? texture.toString() : "null")
//        + "，纹理托管对象=" + (texture != null && texture.isManaged() ? "是" : "否")
//        + "，原始尺寸=" + region.getRegionWidth() + "x" + region.getRegionHeight()
//        + "，区域UV=[" + region.getU() + "," + region.getV() + "," + region.getU2() + "," + region.getV2() + "]"
//        + "，翻转=" + region.isFlipX() + "/" + region.isFlipY()
//        + "，透明度=" + image.getAlpha()
//        + "，旋转=" + image.getRotation());
//  }
//
//  void logText(String owner, String label, TextFont font) {
//    if (!ENABLED || initialized) return;
//    if (font == null) {
//      RenderDiagnostics.record(owner + " 字体对象为空，文本='" + label + "'");
//      return;
//    }
//    BitmapFont bitmapFont = font.getBitmapFont();
//    int width = -1;
//    int height = -1;
//    if (bitmapFont != null) {
//      com.badlogic.gdx.graphics.g2d.GlyphLayout layout =
//          new com.badlogic.gdx.graphics.g2d.GlyphLayout(bitmapFont, label == null ? "" : label);
//      width = Math.round(layout.width);
//      height = Math.round(layout.height);
//    }
//    RenderDiagnostics.record(owner + " 文本='" + label + "'，字体对象="
//        + (bitmapFont != null ? "有效" : "null")
//        + "，行高=" + font.getLineHeight()
//        + "，测量尺寸=" + width + "x" + height);
//  }
//
//  void beginFrame(Painter painter) {
//    if (!ENABLED) return;
//    frame++;
//    RenderDiagnostics.beginFrame(painter);
//  }
//
//  void afterRender(Painter painter, Map<String, Element> elements) {
//    if (!ENABLED || painter == null) return;
//    boolean reportFrame = frame <= INITIAL_VERBOSE_FRAMES || frame % REPEAT_INTERVAL_FRAMES == 0;
//    boolean verbose = reportFrame && lastReportFrame != frame;
//    if (reportFrame) lastReportFrame = frame;
//    if (verbose) {
//      RenderDiagnostics.record("主菜单渲染后检查，元素数量=" + elements.size()
//          + "，屏幕坐标缩放=" + Coords.getScale()
//          + "，设计参考分辨率=" + DESIGN_REFERENCE_WIDTH + "x" + DESIGN_REFERENCE_HEIGHT);
//    }
//    int invalidCount = 0;
//    float screenWidth = painter.getWidth();
//    float screenHeight = painter.getHeight();
//    for (Map.Entry<String, Element> entry : elements.entrySet()) {
//      String name = entry.getKey();
//      Element element = entry.getValue();
//      ElementSnapshot s = snapshot(element);
//      boolean finite = Float.isFinite(s.x) && Float.isFinite(s.y) && Float.isFinite(s.width) && Float.isFinite(s.height);
//      boolean positive = s.width > 0f && s.height > 0f;
//      boolean overlaps = finite && s.right >= 0f && s.left <= screenWidth && s.bottom >= 0f && s.top <= screenHeight;
//      boolean visible = element.visibleSupplier != null && element.visibleSupplier.getAsBoolean();
//      boolean textureReady = s.region != null && s.region.getTexture() != null;
//      boolean valid = finite && positive && overlaps && visible && textureReady;
//      if (!valid) invalidCount++;
//      if (verbose || !valid) {
//        RenderDiagnostics.record(name
//            + " 可见=" + visible
//            + "，纹理=" + (s.region != null ? "有效" : "null")
//            + "，逻辑位置=(" + fmt(s.x) + "," + fmt(s.y) + ")"
//            + "，尺寸=" + fmt(s.width) + "x" + fmt(s.height)
//            + "，屏幕矩形 left=" + fmt(s.left) + ",top=" + fmt(s.top)
//            + ",right=" + fmt(s.right) + ",bottom=" + fmt(s.bottom)
//            + "，视口=" + screenWidth + "x" + screenHeight
//            + "，缩放后宽高=" + fmt(s.scaledWidth) + "x" + fmt(s.scaledHeight)
//            + "，与视口相交=" + overlaps
//            + "，结论=" + (valid ? "通过" : "异常"));
//      }
//      RenderDiagnostics.drawElementBox(painter, name, s.x, s.y, s.width, s.height, valid);
//    }
//    initialized = true;
//    if (verbose) {
//      RenderDiagnostics.record("主菜单元素检查结束：异常 " + invalidCount + "/" + elements.size()
//          + "；绿框为通过，红框为异常；青色覆盖层属于 RenderDiagnostics。");
//    }
//  }
//
//  private ElementSnapshot snapshot(Element element) {
//    ElementSnapshot s = new ElementSnapshot();
//    if (element == null || element.image == null) return s;
//    s.region = element.image.getTextureRegion();
//    s.x = element.image.getX();
//    s.y = element.image.getY();
//    s.width = element.image.getWidth();
//    s.height = element.image.getHeight();
//    s.scaledWidth = s.width * Coords.getScale();
//    s.scaledHeight = s.height * Coords.getScale();
//    // 先按现有 UI 的缩放规则构造矩形；y 向下，故 bottom = y + 高度。
//    s.left = s.x * Coords.getScale();
//    s.top = s.y * Coords.getScale();
//    s.right = s.left + s.scaledWidth;
//    s.bottom = s.top + s.scaledHeight;
//    return s;
//  }
//
//  private static String fmt(float value) {
//    if (Float.isNaN(value)) return "NaN";
//    if (Float.isInfinite(value)) return value > 0 ? "+∞" : "-∞";
//    return String.format(java.util.Locale.ROOT, "%.2f", value);
//  }
//
//  static Map<String, Element> menuElements(Image background, Image logo,
//      Image newGame, Image loadGame, Image options, Image exit) {
//    Map<String, Element> elements = new LinkedHashMap<>();
//    elements.put("background", on(background));
//    elements.put("logo", on(logo));
//    elements.put("buttonNewGame", on(newGame));
//    elements.put("buttonLoadGame", on(loadGame));
//    elements.put("buttonOptions", on(options));
//    elements.put("buttonExit", on(exit));
//    return elements;
//  }
//
//  private static Element on(Image image) {
//    Element element = new Element();
//    element.image = image;
//    // Button 另有 active 状态；普通 Sprite 没有独立可见开关，对象存在即视为可见。
//    if (image instanceof pl.isangeles.senlin.gui.Button) {
//      element.visibleSupplier = () -> ((pl.isangeles.senlin.gui.Button) image).isActive();
//    } else {
//      element.visibleSupplier = () -> true;
//    }
//    return element;
//  }
//
//  static final class Element {
//    Image image;
//    java.util.function.BooleanSupplier visibleSupplier;
//  }
//
//  private static final class ElementSnapshot {
//    TextureRegion region;
//    float x = Float.NaN;
//    float y = Float.NaN;
//    float width = Float.NaN;
//    float height = Float.NaN;
//    float scaledWidth = Float.NaN;
//    float scaledHeight = Float.NaN;
//    float left = Float.NaN;
//    float top = Float.NaN;
//    float right = Float.NaN;
//    float bottom = Float.NaN;
//  }
//}
