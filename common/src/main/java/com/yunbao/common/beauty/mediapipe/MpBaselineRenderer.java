package com.yunbao.common.beauty.mediapipe;

import android.opengl.GLES20;
import com.yunbao.common.utils.LogUtil;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * 阶段1链路基线：必然“肉眼可见”的 GPU 调色渲染器（Texture2D -> Texture2D）
 * 目的：验证 ZEGO 预览/开播链路确实吃到“处理后纹理”，避免再次陷入“滑到最大也没效果”的循环。
 */
public class MpBaselineRenderer {

    private static final String TAG = "MpBaselineRenderer";

    private static final float[] FULL_RECT_VERTICES = {
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
    };

    private static final float[] FULL_RECT_TEX = {
            0f, 1f,
            1f, 1f,
            0f, 0f,
            1f, 0f
    };

    private static final String VERTEX =
            "attribute vec4 aPosition;\n" +
            "attribute vec2 aTexCoord;\n" +
            "varying vec2 vTexCoord;\n" +
            "void main() {\n" +
            "  gl_Position = aPosition;\n" +
            "  vTexCoord = aTexCoord;\n" +
            "}\n";

    // 强可见差异：brightness/contrast + warm(rosy) + mild sharpen
    // 注意：这是“链路验证”用 shader，后续阶段会替换为真正的 A/B/C/D 管线。
    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "varying vec2 vTexCoord;\n" +
            "uniform sampler2D uTexture;\n" +
            "uniform float uBrightness;\n" +   // -0.5..0.5
            "uniform float uContrast;\n" +     // 0.5..2.5
            "uniform float uWarm;\n" +         // 0..1
            "uniform float uSharpen;\n" +      // 0..1
            "uniform float uDebugBorder;\n" +  // 0..1
            "uniform vec2 uTexel;\n" +
            "\n" +
            "vec3 applyBC(vec3 c, float b, float ct) {\n" +
            "  c = c + b;\n" +
            "  c = (c - 0.5) * ct + 0.5;\n" +
            "  return clamp(c, 0.0, 1.0);\n" +
            "}\n" +
            "\n" +
            "vec3 warm(vec3 c, float w) {\n" +
            "  c.r += w * 0.20;\n" +
            "  c.g += w * 0.02;\n" +
            "  c.b -= w * 0.06;\n" +
            "  return clamp(c, 0.0, 1.0);\n" +
            "}\n" +
            "\n" +
            "vec3 sharpen(vec2 uv, vec3 c, float a) {\n" +
            "  if (a <= 0.0001) return c;\n" +
            "  vec3 n = texture2D(uTexture, uv + vec2(0.0, uTexel.y)).rgb;\n" +
            "  vec3 s = texture2D(uTexture, uv + vec2(0.0, -uTexel.y)).rgb;\n" +
            "  vec3 e = texture2D(uTexture, uv + vec2(uTexel.x, 0.0)).rgb;\n" +
            "  vec3 w = texture2D(uTexture, uv + vec2(-uTexel.x, 0.0)).rgb;\n" +
            "  vec3 lap = (n + s + e + w) - c * 4.0;\n" +
            "  return clamp(c - lap * (a * 0.45), 0.0, 1.0);\n" +
            "}\n" +
            "\n" +
            "float borderMask(vec2 uv) {\n" +
            "  float b = 0.0;\n" +
            "  b = max(b, step(uv.x, 0.015));\n" +
            "  b = max(b, step(0.985, uv.x));\n" +
            "  b = max(b, step(uv.y, 0.015));\n" +
            "  b = max(b, step(0.985, uv.y));\n" +
            "  return b;\n" +
            "}\n" +
            "\n" +
            "void main() {\n" +
            "  vec4 color = texture2D(uTexture, vTexCoord);\n" +
            "  vec3 c = color.rgb;\n" +
            "  c = applyBC(c, uBrightness, uContrast);\n" +
            "  c = warm(c, uWarm);\n" +
            "  c = sharpen(vTexCoord, c, uSharpen);\n" +
            "  float bm = borderMask(vTexCoord) * uDebugBorder;\n" +
            "  c = mix(c, vec3(1.0, 0.0, 0.0), bm);\n" +
            "  gl_FragColor = vec4(c, color.a);\n" +
            "}\n";

    private final FloatBuffer mVertexBuf;
    private final FloatBuffer mTexBuf;

    private int mProgram;
    private int mFbo;
    private int mOutTex;
    private int mW, mH;

    private int aPos, aTex;
    private int uTex;
    private int uBrightness, uContrast, uWarm, uSharpen, uDebugBorder, uTexel;

    public MpBaselineRenderer() {
        mVertexBuf = ByteBuffer.allocateDirect(FULL_RECT_VERTICES.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        mVertexBuf.put(FULL_RECT_VERTICES).position(0);
        mTexBuf = ByteBuffer.allocateDirect(FULL_RECT_TEX.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        mTexBuf.put(FULL_RECT_TEX).position(0);
    }

    public void init() {
        if (mProgram != 0) return;
        mProgram = GlUtil.createProgram(VERTEX, FRAGMENT);
        aPos = GLES20.glGetAttribLocation(mProgram, "aPosition");
        aTex = GLES20.glGetAttribLocation(mProgram, "aTexCoord");
        uTex = GLES20.glGetUniformLocation(mProgram, "uTexture");
        uBrightness = GLES20.glGetUniformLocation(mProgram, "uBrightness");
        uContrast = GLES20.glGetUniformLocation(mProgram, "uContrast");
        uWarm = GLES20.glGetUniformLocation(mProgram, "uWarm");
        uSharpen = GLES20.glGetUniformLocation(mProgram, "uSharpen");
        uDebugBorder = GLES20.glGetUniformLocation(mProgram, "uDebugBorder");
        uTexel = GLES20.glGetUniformLocation(mProgram, "uTexel");
    }

    public int process(int inTex, int width, int height,
                       float brightness, float contrast, float warm, float sharpen,
                       float debugBorder) {
        if (mProgram == 0) init();
        ensureFbo(width, height);

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, mFbo);
        GLES20.glViewport(0, 0, width, height);
        GLES20.glUseProgram(mProgram);

        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, mVertexBuf);
        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, mTexBuf);

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inTex);
        GLES20.glUniform1i(uTex, 0);

        GLES20.glUniform1f(uBrightness, brightness);
        GLES20.glUniform1f(uContrast, contrast);
        GLES20.glUniform1f(uWarm, warm);
        GLES20.glUniform1f(uSharpen, sharpen);
        GLES20.glUniform1f(uDebugBorder, debugBorder);
        GLES20.glUniform2f(uTexel, 1f / (float) width, 1f / (float) height);

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);

        GLES20.glDisableVertexAttribArray(aPos);
        GLES20.glDisableVertexAttribArray(aTex);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);

        return mOutTex;
    }

    public void release() {
        try {
            if (mOutTex != 0) {
                int[] t = new int[]{mOutTex};
                GLES20.glDeleteTextures(1, t, 0);
                mOutTex = 0;
            }
            if (mFbo != 0) {
                int[] f = new int[]{mFbo};
                GLES20.glDeleteFramebuffers(1, f, 0);
                mFbo = 0;
            }
            if (mProgram != 0) {
                GLES20.glDeleteProgram(mProgram);
                mProgram = 0;
            }
        } catch (Throwable ignore) {
        }
    }

    private void ensureFbo(int w, int h) {
        if (mFbo != 0 && mOutTex != 0 && mW == w && mH == h) return;
        release();
        init(); // ensure program exists after release()
        mW = w;
        mH = h;
        int[] fb = new int[1];
        GLES20.glGenFramebuffers(1, fb, 0);
        mFbo = fb[0];

        int[] tex = new int[1];
        GLES20.glGenTextures(1, tex, 0);
        mOutTex = tex[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mOutTex);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, mFbo);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, mOutTex, 0);
        int status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            LogUtil.e(TAG, "FBO incomplete: " + status);
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
    }

    static class GlUtil {
        static int createProgram(String vs, String fs) {
            int v = loadShader(GLES20.GL_VERTEX_SHADER, vs);
            int f = loadShader(GLES20.GL_FRAGMENT_SHADER, fs);
            int p = GLES20.glCreateProgram();
            GLES20.glAttachShader(p, v);
            GLES20.glAttachShader(p, f);
            GLES20.glLinkProgram(p);
            int[] link = new int[1];
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, link, 0);
            if (link[0] == 0) {
                String err = GLES20.glGetProgramInfoLog(p);
                GLES20.glDeleteProgram(p);
                throw new RuntimeException("link fail: " + err);
            }
            GLES20.glDeleteShader(v);
            GLES20.glDeleteShader(f);
            return p;
        }

        static int loadShader(int type, String code) {
            int s = GLES20.glCreateShader(type);
            GLES20.glShaderSource(s, code);
            GLES20.glCompileShader(s);
            int[] ok = new int[1];
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) {
                String err = GLES20.glGetShaderInfoLog(s);
                GLES20.glDeleteShader(s);
                throw new RuntimeException("compile fail: " + err);
            }
            return s;
        }
    }
}



