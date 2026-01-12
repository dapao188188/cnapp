package com.yunbao.common.beauty;

import android.graphics.PointF;
import android.opengl.GLES20;
import android.opengl.GLES11Ext;
import android.opengl.Matrix;
import androidx.annotation.Nullable;
import com.yunbao.common.utils.LogUtil;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.List;

/**
 * 轻量 OpenGL 美颜渲染器（纹理输入 -> 纹理输出）
 *
 * 注意：这是一版 PoC，目标是“明显的大眼/瘦脸 + 轻微提亮”，后续可再叠加磨皮/锐化等 Pass。
 */
public class BeautyGLRenderer {

    private static final String TAG = "BeautyGLRenderer";

    private static final String VERTEX =
            "attribute vec4 aPosition;\n" +
            "attribute vec2 aTexCoord;\n" +
            "varying vec2 vTexCoord;\n" +
            "void main() {\n" +
            "  gl_Position = aPosition;\n" +
            "  vTexCoord = aTexCoord;\n" +
            "}\n";

    // Fragment：PoC 版“全套基础美颜 + 大眼/瘦脸”
    // - 磨皮：轻量边缘保留平滑（非重型双边滤波，先保证实时）
    // - 美白：轻微提亮
    // - 红润：整体暖色调（后续可做人脸区域 mask）
    // - 锐化：轻量 Laplacian
    // - 大眼/瘦脸：基于关键点形变
    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "varying vec2 vTexCoord;\n" +
            "uniform sampler2D uTexture;\n" +
            "uniform vec2 uLeftEye;\n" +
            "uniform vec2 uRightEye;\n" +
            "uniform float uLeftEyeR;\n" +
            "uniform float uRightEyeR;\n" +
            "uniform float uBigEye;\n" +
            "uniform vec2 uLeftCheek;\n" +
            "uniform vec2 uRightCheek;\n" +
            "uniform float uCheekR;\n" +
            "uniform float uThinFace;\n" +
            "uniform float uWhiten;\n" +
            "uniform float uSmooth;\n" +
            "uniform float uSharpen;\n" +
            "uniform float uRosy;\n" +
            "uniform vec2 uTexel;\n" +
            "uniform vec2 uFaceCenter;\n" +
            "uniform vec2 uFaceRadius;\n" +
            "\n" +
            "vec2 enlargeEye(vec2 uv, vec2 center, float radius, float strength) {\n" +
            "  if (radius <= 0.0001 || strength <= 0.0001) return uv;\n" +
            "  vec2 d = uv - center;\n" +
            "  float dist = length(d);\n" +
            "  if (dist >= radius) return uv;\n" +
            "  float f = 1.0 - dist / radius;\n" +
            "  // output->source mapping: 缩小采样半径 -> 视觉放大\n" +
            "  float scale = 1.0 - strength * f * f;\n" +
            "  return center + d * scale;\n" +
            "}\n" +
            "\n" +
            "vec2 slimFace(vec2 uv, vec2 center, float radius, float strength, float dir) {\n" +
            "  if (radius <= 0.0001 || strength <= 0.0001) return uv;\n" +
            "  vec2 d = uv - center;\n" +
            "  float dist = length(d);\n" +
            "  if (dist >= radius) return uv;\n" +
            "  float f = 1.0 - dist / radius;\n" +
            "  // dir: -1 左脸向右收，+1 右脸向左收\n" +
            "  uv.x += dir * strength * f * f * 0.06;\n" +
            "  return uv;\n" +
            "}\n" +
            "\n" +
            "float luma(vec3 c) {\n" +
            "  return dot(c, vec3(0.299, 0.587, 0.114));\n" +
            "}\n" +
            "\n" +
            "vec3 smoothBeauty(vec2 uv, vec3 src, float s) {\n" +
            "  if (s <= 0.0001) return src;\n" +
            "  // 5-tap blur\n" +
            "  vec3 c0 = src;\n" +
            "  vec3 c1 = texture2D(uTexture, uv + vec2(uTexel.x, 0.0)).rgb;\n" +
            "  vec3 c2 = texture2D(uTexture, uv + vec2(-uTexel.x, 0.0)).rgb;\n" +
            "  vec3 c3 = texture2D(uTexture, uv + vec2(0.0, uTexel.y)).rgb;\n" +
            "  vec3 c4 = texture2D(uTexture, uv + vec2(0.0, -uTexel.y)).rgb;\n" +
            "  vec3 blur = (c0 + c1 + c2 + c3 + c4) * 0.2;\n" +
            "  float e = abs(luma(c0) - luma(blur));\n" +
            "  // edge preserve: 边缘处减弱磨皮\n" +
            "  float k = clamp(1.0 - e * 8.0, 0.0, 1.0);\n" +
            "  float alpha = s * k;\n" +
            "  return mix(c0, blur, alpha);\n" +
            "}\n" +
            "\n" +
            "vec3 whiten(vec3 c, float w) {\n" +
            "  // w: 0..1\n" +
            "  c = mix(c, vec3(1.0), w * 0.18);\n" +
            "  return c;\n" +
            "}\n" +
            "\n" +
            "vec3 rosy(vec3 c, float r) {\n" +
            "  // r: 0..1, 暖色调\n" +
            "  c.r += r * 0.06;\n" +
            "  c.g += r * 0.01;\n" +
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
            "  return clamp(c - lap * (a * 0.35), 0.0, 1.0);\n" +
            "}\n" +
            "\n" +
            "float faceMask(vec2 uv) {\n" +
            "  // 椭圆 mask + 柔边：1=脸内, 0=脸外\n" +
            "  vec2 d = (uv - uFaceCenter) / uFaceRadius;\n" +
            "  float dist = dot(d, d);\n" +
            "  // dist=1 为边界，0.85~1.05 做过渡\n" +
            "  return 1.0 - smoothstep(0.85, 1.05, dist);\n" +
            "}\n" +
            "\n" +
            "void main() {\n" +
            "  vec2 uv = vTexCoord;\n" +
            "  uv = enlargeEye(uv, uLeftEye, uLeftEyeR, uBigEye);\n" +
            "  uv = enlargeEye(uv, uRightEye, uRightEyeR, uBigEye);\n" +
            "  uv = slimFace(uv, uLeftCheek, uCheekR, uThinFace, -1.0);\n" +
            "  uv = slimFace(uv, uRightCheek, uCheekR, uThinFace, 1.0);\n" +
            "  vec4 color = texture2D(uTexture, uv);\n" +
            "  vec3 c = color.rgb;\n" +
            "  float m = faceMask(uv);\n" +
            "  vec3 b = c;\n" +
            "  b = smoothBeauty(uv, b, uSmooth);\n" +
            "  b = whiten(b, uWhiten);\n" +
            "  b = rosy(b, uRosy);\n" +
            "  b = sharpen(uv, b, uSharpen);\n" +
            "  c = mix(c, b, m);\n" +
            "  color.rgb = c;\n" +
            "  gl_FragColor = color;\n" +
            "}\n";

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

    private final FloatBuffer mVertexBuf;
    private final FloatBuffer mTexBuf;

    private int mProgram = 0;
    private int mFbo = 0;
    private int mOutTex = 0;
    private int mOutW = 0, mOutH = 0;

    // uniforms / attrs
    private int aPos, aTex;
    private int uTex;
    private int uLeftEye, uRightEye, uLeftEyeR, uRightEyeR, uBigEye;
    private int uLeftCheek, uRightCheek, uCheekR, uThinFace, uWhiten;
    private int uSmooth, uSharpen, uRosy, uTexel;
    private int uFaceCenter, uFaceRadius;

    public BeautyGLRenderer() {
        mVertexBuf = ByteBuffer.allocateDirect(FULL_RECT_VERTICES.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        mVertexBuf.put(FULL_RECT_VERTICES).position(0);
        mTexBuf = ByteBuffer.allocateDirect(FULL_RECT_TEX.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        mTexBuf.put(FULL_RECT_TEX).position(0);
    }

    public void init() {
        mProgram = GlUtil.createProgram(VERTEX, FRAGMENT);
        aPos = GLES20.glGetAttribLocation(mProgram, "aPosition");
        aTex = GLES20.glGetAttribLocation(mProgram, "aTexCoord");
        uTex = GLES20.glGetUniformLocation(mProgram, "uTexture");
        uLeftEye = GLES20.glGetUniformLocation(mProgram, "uLeftEye");
        uRightEye = GLES20.glGetUniformLocation(mProgram, "uRightEye");
        uLeftEyeR = GLES20.glGetUniformLocation(mProgram, "uLeftEyeR");
        uRightEyeR = GLES20.glGetUniformLocation(mProgram, "uRightEyeR");
        uBigEye = GLES20.glGetUniformLocation(mProgram, "uBigEye");
        uLeftCheek = GLES20.glGetUniformLocation(mProgram, "uLeftCheek");
        uRightCheek = GLES20.glGetUniformLocation(mProgram, "uRightCheek");
        uCheekR = GLES20.glGetUniformLocation(mProgram, "uCheekR");
        uThinFace = GLES20.glGetUniformLocation(mProgram, "uThinFace");
        uWhiten = GLES20.glGetUniformLocation(mProgram, "uWhiten");
        uSmooth = GLES20.glGetUniformLocation(mProgram, "uSmooth");
        uSharpen = GLES20.glGetUniformLocation(mProgram, "uSharpen");
        uRosy = GLES20.glGetUniformLocation(mProgram, "uRosy");
        uTexel = GLES20.glGetUniformLocation(mProgram, "uTexel");
        uFaceCenter = GLES20.glGetUniformLocation(mProgram, "uFaceCenter");
        uFaceRadius = GLES20.glGetUniformLocation(mProgram, "uFaceRadius");
    }

    public int processTexture(int inTex, int width, int height,
                              @Nullable FacePoints face, BeautyParams params) {
        if (mProgram == 0) {
            init();
        }
        ensureFbo(width, height);

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, mFbo);
        GLES20.glViewport(0, 0, width, height);

        GLES20.glUseProgram(mProgram);

        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, mVertexBuf);

        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, mTexBuf);

        // input texture
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inTex);
        GLES20.glUniform1i(uTex, 0);

        // defaults
        float bigEye = clamp01(params.bigEye / 100f);
        float thinFace = clamp01(params.thinFace / 100f);
        float whiten = clamp01(params.whiten / 100f);
        float smooth = clamp01(params.smooth / 100f);
        float sharpen = clamp01(params.sharpen / 100f);
        float rosy = clamp01(params.rosy / 100f);

        PointF le = face != null ? face.leftEyeCenter : null;
        PointF re = face != null ? face.rightEyeCenter : null;
        PointF lc = calcCheekCenter(face != null ? face.leftCheekPoints : null);
        PointF rc = calcCheekCenter(face != null ? face.rightCheekPoints : null);
        PointF fc = face != null ? face.faceCenter : null;
        float frx = face != null ? face.faceRadiusX : 0f;
        float fry = face != null ? face.faceRadiusY : 0f;

        // 若没脸，关形变，避免乱拉
        if (le == null || re == null) {
            bigEye = 0f;
            thinFace = 0f;
            le = new PointF(0.3f, 0.5f);
            re = new PointF(0.7f, 0.5f);
        }
        if (fc == null || frx <= 0f || fry <= 0f) {
            // 无脸：mask 退化为全屏（避免整个画面变暗/不生效）
            fc = new PointF(width * 0.5f, height * 0.5f);
            frx = width;
            fry = height;
        }
        if (lc == null) lc = new PointF(0.25f, 0.62f);
        if (rc == null) rc = new PointF(0.75f, 0.62f);

        // pixel -> uv
        GLES20.glUniform2f(uLeftEye, le.x / width, 1f - le.y / height);
        GLES20.glUniform2f(uRightEye, re.x / width, 1f - re.y / height);
        GLES20.glUniform1f(uLeftEyeR, (face != null ? face.leftEyeRadius : 0f) / width * 2.0f);
        GLES20.glUniform1f(uRightEyeR, (face != null ? face.rightEyeRadius : 0f) / width * 2.0f);
        GLES20.glUniform1f(uBigEye, bigEye);

        GLES20.glUniform2f(uLeftCheek, lc.x / width, 1f - lc.y / height);
        GLES20.glUniform2f(uRightCheek, rc.x / width, 1f - rc.y / height);
        GLES20.glUniform1f(uCheekR, 0.22f); // uv 半径固定一版，后续可根据脸框自适应
        GLES20.glUniform1f(uThinFace, thinFace);

        GLES20.glUniform1f(uWhiten, whiten);
        GLES20.glUniform1f(uSmooth, smooth);
        GLES20.glUniform1f(uSharpen, sharpen);
        GLES20.glUniform1f(uRosy, rosy);
        GLES20.glUniform2f(uTexel, 1.0f / (float) width, 1.0f / (float) height);

        // face mask
        GLES20.glUniform2f(uFaceCenter, fc.x / width, 1f - fc.y / height);
        GLES20.glUniform2f(uFaceRadius,
                Math.max(0.001f, frx / width),
                Math.max(0.001f, fry / height));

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
        if (mFbo != 0 && mOutTex != 0 && mOutW == w && mOutH == h) return;

        release();

        mOutW = w;
        mOutH = h;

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

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    @Nullable
    private static PointF calcCheekCenter(@Nullable List<PointF> pts) {
        if (pts == null || pts.isEmpty()) return null;
        float sx = 0f, sy = 0f;
        int n = pts.size();
        // 取靠中间的一段点（更接近脸颊）
        int start = n / 3;
        int end = (n * 2) / 3;
        if (end <= start) {
            start = 0;
            end = n;
        }
        int c = 0;
        for (int i = start; i < end; i++) {
            PointF p = pts.get(i);
            sx += p.x;
            sy += p.y;
            c++;
        }
        if (c == 0) return null;
        return new PointF(sx / c, sy / c);
    }

    /**
     * OpenGL 辅助
     */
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


