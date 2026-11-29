package pl.isangeles.senlin.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
//import com.badlogic.gdx.graphics.g2d.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;

import javax.imageio.ImageIO;

/**
 * 黑屏诊断工具：素材加载 / visible / 位置尺寸 / 投影 / 帧截图。
 * 排查结束后整体删除或 Diag.ON=false 即可。
 */
public final class Diag {
    public static boolean ON = true;
    private static int frameNo = 0;
    private static boolean shotSaved = false;
    private static final int SHOT_AT_FRAME = 5;   // 第 5 帧截图（避开第一帧加载抖动）

    private Diag() {}

    /** [A] create() 末尾调用一次：GL 上下文 + 窗口尺寸 */
    public static void context(String tag) {
        if (!ON) return;
        Gdx.app.log("DIAG", tag + " | vendor=" + Gdx.gl.glGetString(GL20.GL_VENDOR)
                + " renderer=" + Gdx.gl.glGetString(GL20.GL_RENDERER)
                + " gl=" + Gdx.gl.glGetString(GL20.GL_VERSION)
                + " | window " + Gdx.graphics.getWidth() + "x" + Gdx.graphics.getHeight());
    }

    /** [B] 纹理完整性：null / 0 尺寸 / 未托管 */
    public static void tex(String tag, Texture t) {
        if (!ON) return;
        if (t == null) { Gdx.app.error("DIAG", tag + " | texture = NULL  << 加载失败"); return; }
        String flag = (t.getWidth() == 0 || t.getHeight() == 0) ? "  << ZERO-SIZE!" : "";
        Gdx.app.log("DIAG", tag + " | tex " + t.getWidth() + "x" + t.getHeight()
                + " managed=" + t.isManaged() + flag);
    }

    /** [C] UI 元素状态：visible / x / y / w / h，自动标红非法值 */
    public static void ui(String tag, boolean visible, float x, float y, float w, float h) {
        if (!ON) return;
        int W = Gdx.graphics.getWidth(), H = Gdx.graphics.getHeight();
        StringBuilder sb = new StringBuilder(tag);
        sb.append(" | visible=").append(visible)
          .append(" pos=(").append(x).append(",").append(y).append(")")
          .append(" size=").append(w).append("x").append(h);
        if (w <= 0 || h <= 0) sb.append("  << ZERO-SIZE 不可能显示");
        if (x + w <= 0 || y + h <= 0 || x >= W || y >= H)
            sb.append("  << 完全在窗口外(").append(W).append("x").append(H).append(")");
        else if (x < 0 || y < 0 || x + w > W || y + h > H)
            sb.append("  << 部分出屏(窗口 ").append(W).append("x").append(H).append(")");
        Gdx.app.log("DIAG", sb.toString());
    }

    /** [D] 世界坐标经投影矩阵后的落点——检查"画到视口外"的元凶 */
    public static void proj(String tag, Matrix4 combined, float x, float y) {
        if (!ON) return;
        Vector3 v = new Vector3(x, y, 0).mul(combined);
        boolean outside = v.x < -1f || v.x > 1f || v.y < -1f || v.y > 1f;
        Gdx.app.log("DIAG", tag + " | world(" + x + "," + y + ") -> clip("
                + String.format("%.3f,%.3f", v.x, v.y) + ")"
                + (outside ? "  << 落在视口外!" : ""));
    }

    /** [E] batch 状态：begin/end 配对检查 */
    public static void batch(String tag, SpriteBatch batch) {
        if (!ON) return;
        Gdx.app.log("DIAG", tag + " | batch.isDrawing=" + batch.isDrawing());
    }

    /** [G] 包住任何可疑加载代码块：抛什么都会把完整堆栈打到控制台 */
    public static void guard(String tag, Runnable r) {
        if (!ON) { r.run(); return; }
        try { r.run(); }
        catch (Throwable t) { Gdx.app.error("DIAG", tag + " | FAILED", t); }
    }

    /** [F] 每帧 render() 开头调用：帧计数 + 第 5 帧自动截屏 */
    public static void frame() {
        if (!ON) return;
        frameNo++;
        if (!shotSaved && frameNo >= SHOT_AT_FRAME) { saveShot(); shotSaved = true; }
        if (frameNo <= 3)
            Gdx.app.log("DIAG", "frame " + frameNo + " | clearColor/绘制由后续各行日志说明");
    }

    /** 帧缓冲截图：OpenGL 实际画出来的内容，与窗口合成器无关（视觉验证金标准） */
    private static void saveShot() {
        try {
            Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0,
                    Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            Pixmap out = new Pixmap(pm.getWidth(), pm.getHeight(), pm.getFormat());
            for (int y = 0; y < pm.getHeight(); y++)
                for (int x = 0; x < pm.getWidth(); x++)
                    out.drawPixel(x, y, pm.getPixel(x, pm.getHeight() - 1 - y)); // GL 原点在左下，翻转
            FileHandle fh = Gdx.files.local("diag-frame-" + frameNo + ".png");

            PixmapIO.writePNG(fh, out);
            Gdx.app.log("DIAG", ">>> 帧截图已保存(实际渲染结果): " + fh.file().getAbsolutePath());
        } catch (Throwable t) {
            Gdx.app.error("DIAG", "截图失败", t);
        }
    }
}