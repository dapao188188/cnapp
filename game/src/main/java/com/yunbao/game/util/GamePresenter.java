package com.yunbao.game.util;

import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.game.GameConsts;
import com.yunbao.game.R;
import com.yunbao.game.bean.GameParam;
import com.yunbao.game.interfaces.GameActionListener;
import com.yunbao.game.views.AbsGameViewHolder;
import com.yunbao.game.views.GameZjhViewHolder;
import com.yunbao.game.views.GameZpViewHolder;
import java.util.List;

/**
 * Created by cxf on 2018/10/31.
 */

public class GamePresenter {

    //是否主播开启游戏
    private volatile boolean mIsEnd;
    //是否在游戏中
    protected volatile boolean mIsGamePlaying;

    private GameParam mGameParam;
    private List<Integer> mGameList;
    private AbsGameViewHolder mGameViewHolder;
    private final GameSoundPool mGameSoundPool;
    private GameActionListener mGameActionListener;

    public GamePresenter() {
        mGameSoundPool = new GameSoundPool();
    }

    public GamePresenter(GameParam param) {
        this();
        setGameParam(param);
    }

    public void setGameParam(GameParam param) {
        mGameParam = param;
        mGameActionListener = param.getGameActionListener();
    }

    public void startGame() {
        if (mGameParam == null) {
            return;
        }
        JSONObject obj = mGameParam.getObj();
        //boolean anchor = mGameParam.isAnchor();
        //if (!anchor) {
            int gameAction = obj.getIntValue("gameaction");
            if (gameAction == 0) {
                gameAction = GameConsts.GAME_ACTION_ZJH;
            }
            int betTime = obj.getIntValue("gametime");
            int[] totalBet = obj.getObject("game", int[].class);
            int[] myBet = obj.getObject("gamebet", int[].class);
            if (gameAction > 0) {
                mIsGamePlaying = true;
                createGameViewHolder(gameAction);
                if (mGameViewHolder != null) {
                    mGameViewHolder.setGameID(obj.getString("gameid"));
                    mGameViewHolder.setBetTime(betTime);
                    mGameViewHolder.setTotalBet(totalBet);
                    mGameViewHolder.setMyBet(myBet);
                    //mGameViewHolder.enterRoomOpenGameWindow();
                }
            }
        //}
    }

    public void setGameList(List<Integer> gameList) {
        mGameList = gameList;
    }

    public List<Integer> getGameList() {
        return mGameList;
    }

    /**
     * 开始游戏
     */
    public void startGame(int gameAction) {
        if (mGameActionListener == null) {
            return;
        }
        if (mGameActionListener.isLinkMicIng()) {
            ToastUtil.show(R.string.live_link_mic_cannot_game);
            return;
        }
        if (mGameViewHolder != null && mGameViewHolder.isBetStarted()) {
            ToastUtil.show(R.string.game_wait_end);
            return;
        }
        mGameActionListener.showGameWindow(gameAction);
    }

    /**
     * 关闭游戏
     */
    public void closeGame() {
        if (mGameViewHolder != null && mGameParam != null) {
            mGameViewHolder.hideGameWindow();
            mGameViewHolder.release();
            mIsGamePlaying = false;
        }
    }

    public boolean isGamePlaying() {
        return mIsGamePlaying;
    }

    public boolean isEnd() {
        return mIsEnd;
    }

    private void createGameViewHolder(int gameAction) {
        AbsGameViewHolder gameViewHolder = null;
        switch (gameAction) {
            case GameConsts.GAME_ACTION_ZJH:
                gameViewHolder = new GameZjhViewHolder(mGameParam, mGameSoundPool);
                break;
            case GameConsts.GAME_ACTION_ZP:
                gameViewHolder = new GameZpViewHolder(mGameParam, mGameSoundPool);
                break;
        }
        if (gameViewHolder != null) {
            mGameViewHolder = gameViewHolder;
            if (mGameActionListener != null) {
                mGameActionListener.onGamePlayChanged(true);
            }
        }
    }

    private void destroyGameViewHolder() {
        if (mGameViewHolder != null) {
            mGameViewHolder.removeFromParent();
            mGameViewHolder.release();
            mGameViewHolder = null;
        }
    }

    /**
     * 收到 智勇三张 socket回调
     */
    public void onGameZjhSocket(JSONObject obj) {
        if (
            mGameParam == null ||
            (mGameParam.isAnchor() && mIsEnd) ||
            (!mGameParam.isAnchor() && !mIsGamePlaying)
        ) {
            return;
        }

        int action = obj.getIntValue("action");
        if (action == GameConsts.GAME_ACTION_OPEN_WINDOW) {
            destroyGameViewHolder();
            createGameViewHolder(GameConsts.GAME_ACTION_ZJH);
        } else if (action == GameConsts.GAME_ACTION_CREATE) {
            if (mGameViewHolder != null) {
                if (!(mGameViewHolder instanceof GameZjhViewHolder)) {
                    destroyGameViewHolder();
                    createGameViewHolder(GameConsts.GAME_ACTION_ZJH);
                }
            } else {
                createGameViewHolder(GameConsts.GAME_ACTION_ZJH);
            }
        } else if (action == GameConsts.GAME_ACTION_CLOSE) {
            mGameViewHolder = null;
            if (mGameActionListener != null) {
                mGameActionListener.onGamePlayChanged(false);
            }
        }
        if (mGameViewHolder != null && mGameViewHolder instanceof GameZjhViewHolder) {
            mGameViewHolder.handleSocket(action, obj);
        }
    }

    /**
     * 收到 炸金花 降临(等待)
     */
    public void onGameZjhJiangLing(JSONObject obj) {
        if (mGameParam == null || !mIsGamePlaying) {
            return;
        }
        if (mGameViewHolder == null) {
            GameZjhViewHolder gameZjhViewHolder = new GameZjhViewHolder(mGameParam, mGameSoundPool);
            gameZjhViewHolder.onUpdateZjhJiangLingUI(obj);
            mGameViewHolder = gameZjhViewHolder;
        } else {
            GameZjhViewHolder gameZjhViewHolder = ((GameZjhViewHolder) mGameViewHolder);
            gameZjhViewHolder.onUpdateZjhJiangLingUI(obj);
        }
    }

    /**
     * 收到 炸金花 投注
     */
    public void onGameZjhTouZhu(JSONObject obj) {
        if (mGameParam == null || !mIsGamePlaying) {
            return;
        }
        if (mGameViewHolder == null) {
            GameZjhViewHolder gameZjhViewHolder = new GameZjhViewHolder(mGameParam, mGameSoundPool);
            gameZjhViewHolder.onUpdateZjhTouZhuUI(obj);
            mGameViewHolder = gameZjhViewHolder;
        } else {
            GameZjhViewHolder gameZjhViewHolder = ((GameZjhViewHolder) mGameViewHolder);
            gameZjhViewHolder.onUpdateZjhTouZhuUI(obj);
        }
    }

    /**
     * 收到 炸金花 开奖
     */
    public void onGameZjhKai(JSONObject obj) {
        if (mGameParam == null || !mIsGamePlaying) {
            return;
        }
        if (mGameViewHolder == null) {
            GameZjhViewHolder gameZjhViewHolder = new GameZjhViewHolder(mGameParam, mGameSoundPool);
            gameZjhViewHolder.onUpdateZjhKaiUI(obj);
            mGameViewHolder = gameZjhViewHolder;
        } else {
            GameZjhViewHolder gameZjhViewHolder = ((GameZjhViewHolder) mGameViewHolder);
            gameZjhViewHolder.onUpdateZjhKaiUI(obj);
        }
    }

    /**
     * 收到 幸运转盘 socket回调
     */
    public void onGameZpSocket(JSONObject obj) {
        if (
            mGameParam == null ||
            (mGameParam.isAnchor() && mIsEnd) ||
            (!mGameParam.isAnchor() && !mIsGamePlaying)
        ) {
            return;
        }

        int action = obj.getIntValue("action");
        if (action == GameConsts.GAME_ACTION_OPEN_WINDOW) {
            destroyGameViewHolder();
            createGameViewHolder(GameConsts.GAME_ACTION_ZP);
        } else if (action == GameConsts.GAME_ACTION_NOTIFY_BET) {
            if (mGameViewHolder != null) {
                if (!(mGameViewHolder instanceof GameZpViewHolder)) {
                    destroyGameViewHolder();
                    createGameViewHolder(GameConsts.GAME_ACTION_ZP);
                }
            } else {
                createGameViewHolder(GameConsts.GAME_ACTION_ZP);
            }
        } else if (action == GameConsts.GAME_ACTION_CLOSE) {
            mGameViewHolder = null;
            if (mGameActionListener != null) {
                mGameActionListener.onGamePlayChanged(false);
            }
        }
        if (mGameViewHolder != null && mGameViewHolder instanceof GameZpViewHolder) {
            mGameViewHolder.handleSocket(action, obj);
        }
    }

    public void setLastCoin(String coin) {
        if (mGameViewHolder != null) {
            mGameViewHolder.setLastCoin(coin);
        }
    }

    public void clearGame() {
        if (mGameViewHolder != null) {
            mGameViewHolder.hideGameWindow();
            mGameViewHolder.release();
        }
        mGameViewHolder = null;
        if (mGameActionListener != null) {
            mGameActionListener.onGamePlayChanged(false);
        }
    }

    public void release() {
        mIsEnd = true;
        if (mGameSoundPool != null) {
            mGameSoundPool.release();
        }
        if (mGameActionListener != null) {
            mGameActionListener.onGamePlayChanged(false);
            mGameActionListener.release();
            mGameActionListener = null;
        }
        mGameList = null;
        if (mGameViewHolder != null) {
            mGameViewHolder.release();
        }
        mGameViewHolder = null;
    }

}
