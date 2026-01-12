package com.yunbao.live.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

public class SoundPoolManager {

    private static SoundPoolManager instance;
    private final SoundPool soundPool;
    private final Map<String, Integer> soundMap = new HashMap<>();
    private Context context;

    private SoundPoolManager() {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(8)
                .build();
    }

    public static SoundPoolManager getInstance() {
        if (instance == null) {
            instance = new SoundPoolManager();
        }
        return instance;
    }

    public void init(Context context) {
        this.context = context.getApplicationContext();
    }

    public void load(String rawFileName) {
        if (context == null) {
            Log.w("SoundPoolManager", "Call init(context) before loading sounds.");
            return;
        }

        int resId = context.getResources().getIdentifier(rawFileName, "raw", context.getPackageName());
        if (resId != 0 && !soundMap.containsKey(rawFileName)) {
            int soundId = soundPool.load(context, resId, 1);
            soundMap.put(rawFileName, soundId);
        }
    }

    public void play(String rawFileName) {
        Integer soundId = soundMap.get(rawFileName);
        if (soundId != null) {
            soundPool.play(soundId, 1f, 1f, 1, 0, 1f);
        } else {
            Log.w("SoundPoolManager", "Sound not loaded: " + rawFileName);
        }
    }

    public void release() {
        soundPool.release();
        soundMap.clear();
    }
}