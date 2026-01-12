package com.yunbao.live.utils;

import android.os.Handler;
import android.view.View;
import android.widget.FrameLayout;

import com.yunbao.live.R;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 跑马灯控制器（全代码实现，不使用SVGA）
 */
public class LightMarqueeController {
    private final Map<Integer, FrameLayout> buttonMap;
    private final List<Integer> orderedIdList;
    private final View highlightView;  // 改为普通View作高亮
    private final Handler handler = new Handler();

    private int currentIndex = 0;
    private boolean isRunning = false;
    private int currentStage = -1;

    private final Map<Integer, String> soundMap = new HashMap<>();
    private FrameLayout lastHighlightedBtn = null;

    public LightMarqueeController(Map<Integer, FrameLayout> buttonMap,
                                  List<Integer> orderedIdList,
                                  View highlightView,
                                  String svgaFileName) {  // 保留参数兼容性，实际不使用
        this.buttonMap = buttonMap;
        this.orderedIdList = orderedIdList;
        this.highlightView = highlightView;
    }

    // 设置每个阶段对应的音效文件
    public void setSoundForStage(int stageIndex, String soundName) {
        soundMap.put(stageIndex, soundName); // 例如 "tick1", "tick2" 等
    }

    public void startMarquee(Integer startId, Integer endId) {
        if (isRunning) return;
        if (!buttonMap.containsKey(startId) || !buttonMap.containsKey(endId)) return;

        isRunning = true;
        currentIndex = orderedIdList.indexOf(startId);
        int startIndex = currentIndex;
        int targetIndex = orderedIdList.indexOf(endId);

        long totalDurationMillis = 14_000L;

        // 原始 delayPlan
        List<Long> rawDelayPlan = buildDelaysFixedByStage(totalDurationMillis);

        int offset = (targetIndex - startIndex + orderedIdList.size()) % orderedIdList.size();
        int fullCycle = orderedIdList.size();
        int totalSteps = offset;

        // ⛑ 关键：扩展 delayPlan，直到步数能满足落在 endId 上
        while (totalSteps < rawDelayPlan.size()) {
            totalSteps += fullCycle;
        }

        // 如果 delay 不够，补充最后一段 delay（使用最后一段的间隔值）
        List<Long> finalDelayPlan = new ArrayList<>();
        while (finalDelayPlan.size() < totalSteps) {
            int index = finalDelayPlan.size();
            if (index < rawDelayPlan.size()) {
                finalDelayPlan.add(rawDelayPlan.get(index));
            } else {
                finalDelayPlan.add(rawDelayPlan.get(rawDelayPlan.size() - 1)); // 重复最后一个值
            }
        }

        playSteps(finalDelayPlan, 0, finalDelayPlan.size(), () -> {
            highlightAtId(endId);
            isRunning = false;
        });
    }

    private List<Long> buildDelaysFixedByStage(long totalDurationMillis) {
        float[] stageFractions = {0.07f, 0.07f, 0.07f, 0.29f, 0.29f, 0.07f, 0.07f, 0.07f};
        long[] stepDurations = {500, 300, 200, 100, 100, 200, 200, 300};

        List<Long> delays = new ArrayList<>();
        for (int i = 0; i < stageFractions.length; i++) {
            long stageTime = (long) (stageFractions[i] * totalDurationMillis);
            long stepInterval = stepDurations[i];

            int steps = (int) (stageTime / stepInterval);
            for (int j = 0; j < steps; j++) {
                delays.add(stepInterval);
            }
        }

        return delays;
    }

    private void playSteps(List<Long> delays, int stepIndex, int totalSteps, Runnable onComplete) {
        if (stepIndex >= totalSteps) {
            // 确保最后一次落点有高亮 + 音效
            int stage = getStageByProgress(1f); // 100% 进度
            highlightAtId(orderedIdList.get((currentIndex - 1 + orderedIdList.size()) % orderedIdList.size()));
            String sound = soundMap.get(stage);
            if (sound != null) {
                SoundPoolManager.getInstance().play(sound);
            }
            onComplete.run();
            if (marqueeListener != null) {
                marqueeListener.onComplete();
            }
            return;
        }

        int idIndex = currentIndex % orderedIdList.size();
        Integer id = orderedIdList.get(idIndex);
        highlightAtId(id);
        currentIndex++;

        // 获取当前阶段并播放对应的音效
        int stage = getStageByProgress(stepIndex / (float) totalSteps);
        if (stage != currentStage) {
            currentStage = stage;
        }

        // 每次跳转播放当前阶段的音效
        String sound = soundMap.get(stage);
        if (sound != null) {
            SoundPoolManager.getInstance().play(sound);
        }

        handler.postDelayed(() ->
                playSteps(delays, stepIndex + 1, totalSteps, onComplete), delays.get(stepIndex));
    }

    private int getStageByProgress(float p) {
        if (p < 0.07f) return 0;
        else if (p < 0.14f) return 1;
        else if (p < 0.21f) return 2;
        else if (p < 0.5f) return 3;
        else if (p < 0.79f) return 4;
        else if (p < 0.86f) return 5;
        else if (p < 0.93f) return 6;
        else return 7;
    }

    public void highlightAtId(Integer id) {
        // 移除上一个按钮的高亮
        if (lastHighlightedBtn != null) {
            lastHighlightedBtn.setForeground(null);
        }

        FrameLayout targetBtn = buttonMap.get(id);
        if (targetBtn == null) return;

        // 给当前按钮添加高亮前景
        targetBtn.setForeground(ContextCompat.getDrawable(targetBtn.getContext(), R.drawable.bg_bamen_marquee_highlight));
        lastHighlightedBtn = targetBtn;

        // highlightView（原SVGA View）不再使用，可选：隐藏或移除
        if (highlightView != null) {
            highlightView.setVisibility(View.GONE);
        }
    }

    public void stop() {
        handler.removeCallbacksAndMessages(null);
        isRunning = false;
        // 清除所有高亮
        if (lastHighlightedBtn != null) {
            lastHighlightedBtn.setForeground(null);
            lastHighlightedBtn = null;
        }
    }


    private MarqueeListener marqueeListener;

    public void setMarqueeListener(MarqueeListener listener) {
        this.marqueeListener = listener;
    }

    public interface MarqueeListener {
        void onComplete();
    }

}