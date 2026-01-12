package com.yunbao.common.utils;

import android.content.Context;
import android.util.ArrayMap;

import com.opensource.svgaplayer.SVGACallback;
import com.opensource.svgaplayer.SVGADrawable;
import com.opensource.svgaplayer.SVGADynamicEntity;
import com.opensource.svgaplayer.SVGAParser;
import com.opensource.svgaplayer.SVGAImageView;
import com.opensource.svgaplayer.SVGAVideoEntity;

import java.net.URL;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class SVGAPlayerManager {
    private static volatile SVGAPlayerManager instance;
    private final SVGAParser parser;
    private final Map<String, SVGAVideoEntity> cache = new ArrayMap<>();

    private SVGAPlayerManager() {
        parser = SVGAParser.Companion.shareParser();
    }

    public static SVGAPlayerManager getInstance() {
        if (instance == null) {
            synchronized (SVGAPlayerManager.class) {
                if (instance == null) {
                    instance = new SVGAPlayerManager();
                }
            }
        }
        return instance;
    }

    // 预加载本地 assets 中的多个文件
    public void preload(String[] assetNames, Runnable onComplete) {
        if (assetNames == null || assetNames.length == 0) {
            if (onComplete != null) onComplete.run();
            return;
        }

        AtomicInteger remaining = new AtomicInteger(assetNames.length);

        for (String name : assetNames) {
            // 已缓存则跳过
            if (cache.containsKey(name)) {
                if (remaining.decrementAndGet() == 0 && onComplete != null) {
                    onComplete.run();
                }
                continue;
            }

            parser.decodeFromAssets(name, new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity videoItem) {
                    cache.put(name, videoItem);
                    if (remaining.decrementAndGet() == 0 && onComplete != null) {
                        onComplete.run();
                    }
                }

                @Override
                public void onError() {
                    if (remaining.decrementAndGet() == 0 && onComplete != null) {
                        onComplete.run();
                    }
                }
            }, null);
        }
    }

    /**
     * 播放本地 asset 的 SVGA
     */
    public void playFromAssets(SVGAImageView imageView, String assetName, int loopCount, OnPlayCallback callback) {
        SVGAVideoEntity entity = cache.get(assetName);
        if (entity != null) {
            playInternal(imageView, entity, loopCount, callback);
        } else {
            // 自动加载后再播放
            parser.decodeFromAssets(assetName, new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity videoItem) {
                    cache.put(assetName, videoItem);
                    playInternal(imageView, videoItem, loopCount, callback);
                }

                @Override
                public void onError() {
                    if (callback != null) callback.onError();
                }
            }, null);
        }
    }

    /**
     * 播放网络 SVGA
     */
    public void playFromUrl(SVGAImageView imageView, String urlStr, int loopCount, OnPlayCallback callback) {
        try {
            URL url = new URL(urlStr);
            parser.decodeFromURL(url, new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity videoItem) {
                    playInternal(imageView, videoItem, loopCount, callback);
                }

                @Override
                public void onError() {
                    if (callback != null) callback.onError();
                }
            },null);
        } catch (Exception e) {
            if (callback != null) callback.onError();
        }
    }

    private void playInternal(SVGAImageView imageView, SVGAVideoEntity entity, int loopCount, OnPlayCallback callback) {
        if (imageView == null) return;
        if (imageView.isAnimating()) {
            stop(imageView);
        }
        SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
        SVGADrawable drawable = new SVGADrawable(entity, dynamicEntity);
        imageView.setImageDrawable(drawable);
        imageView.setLoops(loopCount);
        imageView.setCallback(new SVGACallback() {
            @Override
            public void onPause() {}

            @Override
            public void onFinished() {
                if (callback != null) callback.onFinished();
            }

            @Override
            public void onRepeat() {}

            @Override
            public void onStep(int i, double v) {}
        });
        imageView.startAnimation();
    }

    public void stop(SVGAImageView imageView) {
        imageView.stopAnimation();
        imageView.clearAnimation();
    }

    public interface OnPlayCallback {
        void onFinished();
        void onError();
    }
}