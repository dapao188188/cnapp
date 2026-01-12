package com.yunbao.live.bean;

import com.yunbao.common.bean.LiveGiftBean;

public class LevelProgressBean extends LiveGiftBean {



    private LevelBean top_level;
    private LevelBean user_level;

    public LevelBean getTop_level() {
        return top_level;
    }

    public void setTop_level(LevelBean top_level) {
        this.top_level = top_level;
    }

    public LevelBean getUser_level() {
        return user_level;
    }

    public void setUser_level(LevelBean user_level) {
        this.user_level = user_level;
    }

    public LevelBean getNext_level() {
        return next_level;
    }

    public void setNext_level(LevelBean next_level) {
        this.next_level = next_level;
    }

    public long getProgress() {
        return progress;
    }

    public void setProgress(long progress) {
        this.progress = progress;
    }

    private LevelBean next_level;


    public class LevelBean{
        public int getLevelid() {
            return levelid;
        }

        public void setLevelid(int levelid) {
            this.levelid = levelid;
        }

        public long getLevel_up() {
            return level_up;
        }

        public void setLevel_up(long level_up) {
            this.level_up = level_up;
        }

        private int levelid;

        private long level_up;
    };

    private long progress;

}
