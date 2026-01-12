package com.yunbao.common.beauty.gpupixel;

import android.content.Context;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;

/**
 * GPUPixel 兼容性探测（避免部分机型因 EGL/Pbuffer 不支持导致 native 崩溃）
 *
 * 结论：GPUPixel 的内部实现依赖创建 EGL Pbuffer 离屏上下文；
 * 若设备 EGL 实现不支持/配置选择失败，后续调用 OpenGL 可能直接 SIGSEGV。
 *
 * 这里先用 Java 层做一次“最小 EGL Pbuffer 可用性测试”，失败则禁用 GPUPIXEL 引擎。
 */
public final class GPUPixelCompat {

    private static volatile Boolean sPbufferSupported;

    private GPUPixelCompat() {}

    public static boolean isPbufferEglSupported(Context context) {
        if (sPbufferSupported != null) {
            return sPbufferSupported;
        }
        synchronized (GPUPixelCompat.class) {
            if (sPbufferSupported != null) {
                return sPbufferSupported;
            }
            boolean ok = false;
            EGLDisplay display = EGL14.EGL_NO_DISPLAY;
            EGLContext eglContext = EGL14.EGL_NO_CONTEXT;
            EGLSurface surface = EGL14.EGL_NO_SURFACE;
            try {
                display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
                if (display == EGL14.EGL_NO_DISPLAY) {
                    ok = false;
                } else if (!EGL14.eglInitialize(display, new int[1], 0, new int[1], 0)) {
                    ok = false;
                } else {
                    int[] configAttribs = new int[] {
                            EGL14.EGL_RED_SIZE, 8,
                            EGL14.EGL_GREEN_SIZE, 8,
                            EGL14.EGL_BLUE_SIZE, 8,
                            EGL14.EGL_ALPHA_SIZE, 8,
                            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                            EGL14.EGL_NONE
                    };
                    EGLConfig[] configs = new EGLConfig[1];
                    int[] numConfigs = new int[1];
                    if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
                            || numConfigs[0] <= 0) {
                        ok = false;
                    } else {
                        int[] ctxAttribs = new int[] { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE };
                        eglContext = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0);
                        if (eglContext == null || eglContext == EGL14.EGL_NO_CONTEXT) {
                            ok = false;
                        } else {
                            int[] pbufferAttribs = new int[] { EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE };
                            surface = EGL14.eglCreatePbufferSurface(display, configs[0], pbufferAttribs, 0);
                            if (surface == null || surface == EGL14.EGL_NO_SURFACE) {
                                ok = false;
                            } else {
                                ok = EGL14.eglMakeCurrent(display, surface, surface, eglContext);
                            }
                        }
                    }
                }
            } catch (Throwable ignore) {
                ok = false;
            } finally {
                try {
                    if (display != EGL14.EGL_NO_DISPLAY) {
                        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                        if (surface != EGL14.EGL_NO_SURFACE) {
                            EGL14.eglDestroySurface(display, surface);
                        }
                        if (eglContext != EGL14.EGL_NO_CONTEXT) {
                            EGL14.eglDestroyContext(display, eglContext);
                        }
                        EGL14.eglTerminate(display);
                    }
                } catch (Throwable ignore) {
                }
            }
            sPbufferSupported = ok;
            return ok;
        }
    }
}


