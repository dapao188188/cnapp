package com.yunbao.live.dialog;

import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;

/**
 * 押八门中奖礼物展示映射
 */
final class LiveBamenRewardUiMapper {

    private LiveBamenRewardUiMapper() {
    }

    static int getUnitIconRes(int giftId) {
        switch (giftId) {
            case 127:
                return R.drawable.bamen_infantry;      // 步兵
            case 120:
                return R.drawable.bamen_scout;         // 侦察兵
            case 121:
                return R.drawable.bamen_machinegun;    // 机枪兵
            case 122:
                return R.drawable.bamen_sniper;        // 狙击兵
            case 123:
                return R.drawable.bamen_armor;         // 装甲兵
            case 124:
                return R.drawable.bamen_cavalry;       // 骑兵
            case 126:
                return R.drawable.bamen_special;       // 特战兵
            case 125:
                return R.drawable.bamen_heavy;         // 重装兵
            default:
                return 0;
        }
    }

    static String getUnitName(int giftId) {
        switch (giftId) {
            case 127:
                return WordUtil.getString(R.string.bamen_unit_infantry);
            case 120:
                return WordUtil.getString(R.string.bamen_unit_scout);
            case 121:
                return WordUtil.getString(R.string.bamen_unit_machinegun);
            case 122:
                return WordUtil.getString(R.string.bamen_unit_sniper);
            case 123:
                return WordUtil.getString(R.string.bamen_unit_armor);
            case 124:
                return WordUtil.getString(R.string.bamen_unit_cavalry);
            case 126:
                return WordUtil.getString(R.string.bamen_unit_special);
            case 125:
                return WordUtil.getString(R.string.bamen_unit_heavy);
            default:
                return "";
        }
    }
}


