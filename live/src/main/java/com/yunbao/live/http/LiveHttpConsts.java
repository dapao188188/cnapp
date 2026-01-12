package com.yunbao.live.http;

/**
 * Created by cxf on 2019/3/21.
 */

public class LiveHttpConsts {
    public static final String GET_COIN = "getCoin";
    public static final String GET_USER_LIST = "getUserList";
    public static final String GET_LIVE_USER_RANK = "getLiveUserRank";
    public static final String ROOM_CHARGE = "roomCharge";
    public static final String TIME_CHARGE = "timeCharge";
    public static final String GET_LIVE_RECORD = "getLiveRecord";
    public static final String GET_ALI_CDN_RECORD = "getAliCdnRecord";
    public static final String GET_ALL_IMPRESS = "getAllImpress";
    public static final String SET_IMPRESS = "setImpress";
    public static final String GET_ADMIN_LIST = "getAdminList";
    public static final String SET_ADMIN = "setAdmin";
    public static final String GET_LIVE_SHUT_UP_LIST = "getLiveShutUpList";
    public static final String LIVE_CANCEL_SHUT_UP = "LiveCancelShutUp";
    public static final String GET_LIVE_BLACK_LIST = "getLiveBlackList";
    public static final String LIVE_CANCEL_BLACK = "liveCancelBlack";
    public static final String GET_LIVE_END_INFO = "getLiveEndInfo";
    public static final String SET_REPORT = "setReport";
    public static final String GET_LIVE_REPORT_LIST = "getLiveReportList";
    public static final String GET_LIVE_USER = "getLiveUser";
    public static final String KICKING = "kicking";
    public static final String SET_SHUT_UP = "setShutUp";
    public static final String SUPER_CLOSE_ROOM = "superCloseRoom";
    public static final String GET_SUPER_FORBID_TIME = "getSuperForbidTime";
    public static final String GET_GUARD_BUY_LIST = "getGuardBuyList";
    public static final String BUY_GUARD = "buyGuard";
    public static final String GET_GUARD_LIST = "getGuardList";
    public static final String GET_LINK_MIC_STREAM = "getLinkMicStream";
    public static final String LINK_MIC_SHOW_VIDEO = "linkMicShowVideo";
    public static final String SET_LINK_MIC_ENABLE = "setLinkMicEnable";
    public static final String CHECK_LINK_MIC_ENABLE = "checkLinkMicEnable";
    public static final String GET_SW_RTC_TOKEN = "getSwRtcToken";
    public static final String GET_SW_RTC_PKTOKEN = "getSwRtcPKToken";
    public static final String LIVE_PK_CHECK_LIVE = "livePkCheckLive";
    public static final String SEND_RED_PACK = "sendRedPack";
    public static final String GET_RED_PACK_LIST = "getRedPackList";
    public static final String ROB_RED_PACK = "robRedPack";
    public static final String GET_RED_PACK_RESULT = "getRedPackResult";
    public static final String SEND_DANMU = "sendDanmu";
    public static final String CHECK_LIVE = "checkLive";
    public static final String ENTER_ROOM = "enterRoom";
    public static final String GET_GIFT_LIST = "getGiftList";
    public static final String LINGQU_DELICACY="Delicacy.Lingqu_delicacy";
    public static final String GET_LINGQU_DETAIL = "Delicacy.GetLingquDetail";
    public static final String DELICACY_RECORD="Delicacy.GetWin";
    public static final String SEND_GIFT = "sendGift";
    public static final String LIVE_PK_SEARCH_ANCHOR = "livePkSearchAnchor";
    public static final String GET_LIVE_PK_LIST = "getLivePkList";
    public static final String SEARCH_MUSIC = "searchMusic";
    public static final String GET_MUSIC_URL = "getMusicUrl";
    public static final String CREATE_ROOM = "createRoom";
    public static final String BACK_LIVE = "BackLive";
    public static final String CHANGE_LIVE = "changeLive";
    public static final String STOP_LIVE = "stopLive";
    public static final String GET_LIVE_BAN_INFO = "getLiveBanInfo";
    public static final String GET_LIVE_SDK = "getLiveSdk";
    public static final String GET_TX_LINK_MIC_ACC_URL = "getTxLinkMicAccUrl";
    public static final String LINK_MIC_TX_MIX_STREAM = "linkMicTxMixStream";
    public static final String GET_MY_ADMIN_ROOM_LIST = "getMyAdminRoomList";
    public static final String GET_LIVE_GIFT_PRIZE_POOL = "getLiveGiftPrizePool";
    public static final String ANCHOR_CHECK_LIVE = "anchorCheckLive";
    public static final String CHECK_SOCKET_CONNECT = "checkSocketConnect";
    public static final String GET_LIVE_INFO = "getLiveInfo";
    public static final String GET_TURN_TABLE = "GetTurntable";
    public static final String SIGN_LOG_SIGN = "Signlog.Sign";
    public static final String TURN = "Turn";
    public static final String GET_WIN = "Turntable.GetWin";
    // 全站活动转盘
    public static final String GLOBAL_TURNTABLE_STATE = "globalTurntableState";
    public static final String GLOBAL_TURNTABLE_BET = "globalTurntableBet";
    public static final String COIN_RECORD_LIST = "Coinrecord.list";
    public static final String CLEAR_TURN_RECORD = "clearTurnRecord";
    public static final String GET_BACK_PACK = "Backpack.getBackpack";
    public static final String LEVEL_PROGRESS = "User.Level_progress";
    public static final String CONSUME_PROGRESS = "User.consume_progress";
    public static final String HAS_ONE_EXCHANGE_STATUS = "Backpack.hasOneExchangeStatus";
    public static final String ONE_EXCHANGE = "Backpack.oneExchange";
    // 云票 -> 钻石 代兑（主播给他人兑换）
    public static final String VOTES_TO_DIAMOND_EXCHANGE = "Backpack.votesToDiamondExchange";
    // 兑换成功后刷新用户云票余额
    public static final String REFRESH_BASE_INFO = "User.getBaseInfo";
    public static final String GET_ONE_EXCHANGE_LOG = "Backpack.getOneExchangeLog";
    // 云票 -> 钻石 兑换记录（主播侧查询）
    public static final String GET_VOTES_DIAMOND_EXCHANGE_LOG = "Backpack.getVotesDiamondExchangeLog";
    // 云票 -> 钻石 兑换记录（普通用户侧：收到的兑换）
    public static final String GET_VOTES_DIAMOND_EXCHANGE_RECEIVE_LOG = "Backpack.getVotesDiamondExchangeReceiveLog";
    public static final String GET_SALE = "Shop.GetSale";
    public static final String SET_SALE = "Shop.SetSale";
    public static final String SET_PLAT_GOODS_SALE = "setPlatGoodsSale";
    public static final String SEARCH_LIVE_GOODS_LIST = "Shop.GetGoodsList";
    public static final String SEARCH_LIVE_PLAT_GOODS_LIST = "searchLivePlatGoodsList";
    public static final String SET_LIVE_GOODS_SHOW = "setLiveGoodsShow";
    public static final String GET_DAILY_TASK = "getDailyTask";
    public static final String DAILY_TASK_SHARE_LIVE = "dailyTaskShareLive";
    public static final String DAILY_TASK_REWARD = "dailyTaskReward";

    // 独立任务系统（IncomeTask.*）
    public static final String INCOME_TASK_DAILY_STATUS = "incomeTaskDailyStatus";
    public static final String INCOME_TASK_DAILY_CLAIM = "incomeTaskDailyClaim";
    public static final String INCOME_TASK_SIGN_STATUS = "incomeTaskSignStatus";
    public static final String INCOME_TASK_SIGN_CLAIM = "incomeTaskSignClaim";
    public static final String APPLY_VOICE_LIVE_MIC = "applyVoiceLiveMic";
    public static final String CANCEL_VOICE_LIVE_MIC = "cancelVoiceLiveMic";
    public static final String GET_VOICE_MIC_APPLY_LIST = "getVoiceMicApplyList";
    public static final String USER_DOWN_VOICE_MIC = "userDownVoiceMic";
    public static final String HANDLE_VOICE_MIC_APPLY = "handleVoiceMicApply";
    public static final String GET_VOICE_CONTROL_LIST = "getVoiceControlList";
    public static final String BAN_EMPTY_MIC_POSITION = "banEmptyMicPosition";
    public static final String CLOSE_USER_VOICE_MIC = "closeUserVoiceMic";
    public static final String CHANGE_VOICE_MIC_OPEN = "changeVoiceMicOpen";
    public static final String GET_VOICE_MIC_STREAM = "getVoiceMicStream";
    public static final String GET_VOICE_LIVE_PULL_STREAMS = "getVoiceLivePullStreams";
    public static final String GET_NEW_UP_MIC_PULL_URL = "getNewUpMicPullUrl";
    public static final String SET_USER_HOME_BG_IMG = "setUserHomeBgImg";
    public static final String GAME_GET_XQTB_INFO = "gameGetXqtbInfo";
    public static final String GAME_XQTB_PLAY = "gameXqtbPlay";
    public static final String GAME_XQTB_RECORD = "gameXqtbRecord";
    public static final String GAME_XQTB_RANK = "gameXqtbRank";
    public static final String GET_PACK_GIFT_LIST = "getPackGiftList";
    public static final String GAME_GET_LUCKPAN_INFO = "gameGetLuckpanInfo";
    public static final String GAME_LUCKPAN_PLAY = "gameLuckpanPlay";
    public static final String GAME_LUCKPAN_RECORD = "gameLuckpanRecord";
    public static final String GAME_LUCKPAN_RANK = "gameLuckpanRank";
    public static final String FEEDBACK_DETAIL = "App.feedback.apply";

}
