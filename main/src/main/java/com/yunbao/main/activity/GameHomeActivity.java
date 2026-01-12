package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.scwang.smart.refresh.layout.SmartRefreshLayout;
import com.scwang.smart.refresh.layout.api.RefreshLayout;
import com.scwang.smart.refresh.layout.listener.OnLoadMoreListener;
import com.scwang.smart.refresh.layout.listener.OnRefreshListener;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.GameWebViewActivity;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.main.R;
import com.yunbao.main.adapter.GameHomeCategoryAdapter;
import com.yunbao.main.adapter.GameHomeContentAdapter;
import com.yunbao.main.adapter.GameHomeLeftMenuAdapter;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 独立游戏首页（游戏大厅）
 * - 顶部：标题 + 搜索
 * - 分类：OneAPI categoryCode（LIVE/SLOTS/...）
 * - 列表：网格展示
 */
public class GameHomeActivity extends AbsActivity {

    private SmartRefreshLayout mRefreshLayout;
    private RecyclerView mPlayTypeRv;
    private RecyclerView mCategoryRv;
    private RecyclerView mGameRv;
    private RecyclerView mLeftMenuRv;
    private View mEmptyView;
    private EditText mSearchEdit;
    private ImageView mSearchClearBtn;
    private TextView mBalanceTv;
    private TextView mBalanceTipTv;

    private GameHomeCategoryAdapter mPlayTypeAdapter;
    private GameHomeCategoryAdapter mCategoryAdapter;
    private GameHomeContentAdapter mContentAdapter;
    private GameHomeLeftMenuAdapter mLeftMenuAdapter;

    private final List<GameHomeCategoryAdapter.CategoryItem> mPlayTypes = new ArrayList<>();
    private final List<GameHomeCategoryAdapter.CategoryItem> mCategories = new ArrayList<>();
    private final List<HomeGameBean> mGames = new ArrayList<>();
    private final List<HomeGameBean> mRecent = new ArrayList<>();
    private final List<HomeGameBean> mRecommend = new ArrayList<>();

    private String mCategoryCode;
    private String mGameType = "2"; // 默认：老虎机
    private String mSearchKey = "";
    private int mPage = 1;

    private static final String SP_NG_RECENT = "ng_recent_games";
    private static final int RECENT_MAX = 12;
    private static final int RECOMMEND_FETCH_SIZE = 60;

    public static void forward(Context context) {
        Intent intent = new Intent(context, GameHomeActivity.class);
        context.startActivity(intent);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_game_home;
    }

    @Override
    protected boolean isStatusBarWhite() {
        // 暗色主题：状态栏图标用浅色
        return true;
    }

    @Override
    protected void main(Bundle savedInstanceState) {
        setTitle(WordUtil.getString(R.string.live_game));

        mRefreshLayout = findViewById(R.id.refreshLayout);
        mPlayTypeRv = findViewById(R.id.rv_playtype);
        mCategoryRv = findViewById(R.id.rv_category);
        mGameRv = findViewById(R.id.rv_games);
        mLeftMenuRv = findViewById(R.id.rv_left_menu);
        mEmptyView = findViewById(R.id.empty_view);
        mSearchEdit = findViewById(R.id.et_search);
        mSearchClearBtn = findViewById(R.id.iv_search_clear);
        mBalanceTv = findViewById(R.id.tv_game_balance);
        mBalanceTipTv = findViewById(R.id.tv_game_balance_tip);

        refreshBalanceUi();
        loadRecentFromSp();

        // 玩法一级导航：改为左侧抽屉菜单（更稳，减少误触）
        buildPlayTypes();
        if (mPlayTypeRv != null) {
            // 保留旧控件但隐藏（layout 已 gone）
            mPlayTypeRv.setAdapter(null);
        }
        if (mLeftMenuRv != null) {
            mLeftMenuRv.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            mLeftMenuAdapter = new GameHomeLeftMenuAdapter(mContext, mPlayTypes);
            mLeftMenuAdapter.setSelectedCode(mGameType);
            mLeftMenuAdapter.setOnMenuClickListener(new GameHomeLeftMenuAdapter.OnMenuClickListener() {
                @Override
                public void onClick(GameHomeCategoryAdapter.CategoryItem item, int position) {
                    if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
                        return;
                    }
                    if (item == null || TextUtils.isEmpty(item.code)) return;
                    if (TextUtils.equals(mGameType, item.code)) {
                        return;
                    }
                    mGameType = item.code;
                    mPage = 1;
                    // 玩法切换：二级厂商联动刷新，并重置推荐位
                    mCategoryCode = null;
                    mRecommend.clear();
                    if (mContentAdapter != null) {
                        mContentAdapter.setRecommendAll(mRecommend);
                    }
                    if (mLeftMenuAdapter != null) {
                        mLeftMenuAdapter.setSelectedCode(mGameType);
                        mLeftMenuAdapter.notifyDataSetChanged();
                    }
                    loadCategories();
                }
            });
            mLeftMenuRv.setAdapter(mLeftMenuAdapter);
        }

        mCategoryRv.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
        mCategoryAdapter = new GameHomeCategoryAdapter(mContext, mCategories);
        mCategoryAdapter.setOnItemClickListener(new GameHomeCategoryAdapter.OnCategoryClickListener() {
            @Override
            public void onClick(GameHomeCategoryAdapter.CategoryItem item, int position) {
                if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
                    return;
                }
                mCategoryCode = item.code;
                mPage = 1;
                loadGameList(true);
            }
        });
        mCategoryRv.setAdapter(mCategoryAdapter);

        // “娱乐城大厅”内容流：最近玩 / 热门推荐 / 全部游戏
        // 2 列：卡片更大更像主流游戏大厅，且不易“变形”
        final int spanCount = 2;
        GridLayoutManager glm = new GridLayoutManager(mContext, spanCount, RecyclerView.VERTICAL, false);
        mContentAdapter = new GameHomeContentAdapter(mContext);
        mContentAdapter.setOnGameClick(new OnItemClickListener<HomeGameBean>() {
            @Override
            public void onItemClick(HomeGameBean bean, int position) {
                if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
                    return;
                }
                addRecent(bean);
                requestGameUrl(bean != null ? bean.getCode() : null);
            }
        });
        mContentAdapter.setOnClearRecent(new Runnable() {
            @Override
            public void run() {
                clearRecent();
            }
        });
        glm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                    return mContentAdapter.getSpanSize(position, spanCount);
            }
        });
        mGameRv.setLayoutManager(glm);
        mGameRv.setAdapter(mContentAdapter);
        // 初始填充（最近玩优先）
        mContentAdapter.setRecent(mRecent);

        if (mRefreshLayout != null) {
            mRefreshLayout.setEnableRefresh(true);
            mRefreshLayout.setEnableLoadMore(true);
            mRefreshLayout.setOnRefreshListener(new OnRefreshListener() {
                @Override
                public void onRefresh(@NonNull RefreshLayout refreshLayout) {
                    mPage = 1;
                    loadCategories();
                }
            });
            mRefreshLayout.setOnLoadMoreListener(new OnLoadMoreListener() {
                @Override
                public void onLoadMore(@NonNull RefreshLayout refreshLayout) {
                    mPage++;
                    loadGameList(false);
                }
            });
        }

        setupSearch();
        loadCategories();
    }

    private void setupSearch() {
        if (mSearchEdit == null) return;
        if (mSearchClearBtn != null) {
            mSearchClearBtn.setOnClickListener(v -> {
                try {
                    mSearchEdit.setText("");
                } catch (Throwable ignore) {
                }
            });
        }
        mSearchEdit.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    doSearch();
                    return true;
                }
                return false;
            }
        });
        mSearchEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (mSearchClearBtn != null) {
                    mSearchClearBtn.setVisibility(TextUtils.isEmpty(s) ? View.GONE : View.VISIBLE);
                }
                // 空文本：恢复全量（前端过滤）
                if (TextUtils.isEmpty(s)) {
                    mSearchKey = "";
                    mPage = 1;
                    // 恢复推荐位
                    loadRecommendFromServer();
                    loadGameList(true);
                } else {
                    // 搜索态：隐藏推荐位（避免干扰）
                    mRecommend.clear();
                    if (mContentAdapter != null) {
                        mContentAdapter.setRecommendAll(mRecommend);
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void refreshBalanceUi() {
        try {
            if (mBalanceTv == null) return;
            String coinStr = CommonAppConfig.getInstance().getUserBean() != null ? CommonAppConfig.getInstance().getUserBean().getCoin() : null;
            long coin = 0;
            if (!TextUtils.isEmpty(coinStr)) {
                coin = Long.parseLong(coinStr);
            }
            double yuan = coin / 1000.0;
            mBalanceTv.setText(String.format("平台余额：%s钻石 (≈¥%.2f)", String.valueOf(coin), yuan));
            if (mBalanceTipTv != null) {
                mBalanceTipTv.setText("提示：切换玩法/厂商后选择游戏进入");
            }
        } catch (Throwable ignore) {
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null && mSearchEdit != null) {
                imm.hideSoftInputFromWindow(mSearchEdit.getWindowToken(), 0);
            }
        } catch (Throwable ignore) {
        }
    }

    private void doSearch() {
        if (mSearchEdit == null) return;
        String key = mSearchEdit.getText() != null ? mSearchEdit.getText().toString().trim() : "";
        mSearchKey = key;
        hideKeyboard();
        mPage = 1;
        loadGameList(true);
    }

    private void loadCategories() {
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_CATEGORY);
        MainHttpUtil.getGameCategorys(mGameType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (isFinishing()) return;
                finishRefresh(true);
                if (code != 0 || info == null || info.length == 0) {
                    ToastUtil.show(msg);
                    return;
                }
                JSONObject obj = JSON.parseObject(info[0]);
                List<HomeGameBean> list = JSON.parseArray(obj.getString("list"), HomeGameBean.class);
                mCategories.clear();
                if (list != null) {
                    for (HomeGameBean b : list) {
                        if (b == null) continue;
                        String cc = b.getCategory();
                        if (TextUtils.isEmpty(cc)) continue;
                        mCategories.add(new GameHomeCategoryAdapter.CategoryItem(cc, mapCategoryLabel(cc)));
                    }
                }
                if (mCategoryAdapter != null) {
                    mCategoryAdapter.setSelectedCode(mCategoryCode);
                    mCategoryAdapter.notifyDataSetChanged();
                }
                if (!mCategories.isEmpty()) {
                    if (TextUtils.isEmpty(mCategoryCode)) {
                        mCategoryCode = mCategories.get(0).code;
                        if (mCategoryAdapter != null) {
                            mCategoryAdapter.setSelectedCode(mCategoryCode);
                            mCategoryAdapter.notifyDataSetChanged();
                        }
                    }
                    mPage = 1;
                    loadRecommendFromServer();
                    loadGameList(true);
                } else {
                    showEmpty(true);
                }
            }
        });
    }

    private void loadGameList(final boolean clear) {
        if (TextUtils.isEmpty(mCategoryCode)) {
            showEmpty(true);
            finishRefresh(true);
            return;
        }
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_LIST);
        MainHttpUtil.getGameList(mSearchKey, mCategoryCode, mGameType, mPage, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (isFinishing()) return;
                if (code != 0 || info == null || info.length == 0) {
                    finishLoadMore(false);
                    ToastUtil.show(msg);
                    return;
                }
                JSONObject obj = JSON.parseObject(info[0]);
                int pageSize = safeParseInt(obj.getString("page_size"), 20);
                int total = safeParseInt(obj.getString("total"), 0);

                List<HomeGameBean> dataList = JSON.parseArray(obj.getString("list"), HomeGameBean.class);
                if (clear) {
                    mGames.clear();
                }
                if (dataList != null && !dataList.isEmpty()) {
                    // 兜底：部分后端可能不支持 name 搜索，这里做一次前端过滤（体验更好）
                    if (!TextUtils.isEmpty(mSearchKey)) {
                        for (HomeGameBean it : dataList) {
                            if (it == null) continue;
                            String n = it.getName();
                            if (n != null && n.toLowerCase().contains(mSearchKey.toLowerCase())) {
                                mGames.add(it);
                            }
                        }
                    } else {
                        mGames.addAll(dataList);
                    }
                }
                if (mContentAdapter != null) {
                    mContentAdapter.setGames(mGames);
                    if (!mRecommend.isEmpty()) {
                        mContentAdapter.setRecommendAll(mRecommend);
                    }
                    mContentAdapter.setRecent(mRecent);
                }
                showEmpty(mGames.isEmpty());
                updateMoreState(total, mPage, pageSize);
            }
        });
    }

    /**
     * 热门推荐：从后端推荐位输出读取（总后台 is_recommend=1）
     * - 非搜索态才展示
     * - 取 60 条作为推荐池，前端“换一批”仅在本地轮换，避免频繁请求
     */
    private void loadRecommendFromServer() {
        if (!TextUtils.isEmpty(mSearchKey)) return;
        if (TextUtils.isEmpty(mCategoryCode)) return;
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_RECOMMEND);
        MainHttpUtil.getGameRecommend(mCategoryCode, mGameType, 1, RECOMMEND_FETCH_SIZE, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (isFinishing()) return;
                if (code != 0 || info == null || info.length == 0) {
                    // 不提示 toast，避免影响主流程；推荐为空就不展示
                    mRecommend.clear();
                    if (mContentAdapter != null) {
                        mContentAdapter.setRecommendAll(mRecommend);
                    }
                    return;
                }
                JSONObject obj = JSON.parseObject(info[0]);
                List<HomeGameBean> list = JSON.parseArray(obj.getString("list"), HomeGameBean.class);
                mRecommend.clear();
                if (list != null && !list.isEmpty()) {
                    mRecommend.addAll(list);
                }
                if (mContentAdapter != null) {
                    mContentAdapter.setRecommendAll(mRecommend);
                }
            }
        });
    }

    private void loadRecentFromSp() {
        try {
            String json = SpUtil.getInstance().getStringValue(SP_NG_RECENT);
            if (TextUtils.isEmpty(json)) return;
            JSONArray arr = JSON.parseArray(json);
            if (arr == null || arr.isEmpty()) return;
            mRecent.clear();
            for (int i = 0; i < arr.size(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (o == null) continue;
                HomeGameBean b = new HomeGameBean();
                b.setCode(o.getString("code"));
                b.setName(o.getString("name"));
                b.setIcon(o.getString("icon"));
                b.setCategory(o.getString("category"));
                if (!TextUtils.isEmpty(b.getCode())) {
                    mRecent.add(b);
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private void persistRecent() {
        try {
            JSONArray arr = new JSONArray();
            for (HomeGameBean b : mRecent) {
                if (b == null) continue;
                JSONObject o = new JSONObject();
                o.put("code", b.getCode());
                o.put("name", b.getName());
                o.put("icon", b.getIcon());
                o.put("category", b.getCategory());
                arr.add(o);
            }
            SpUtil.getInstance().setStringValue(SP_NG_RECENT, arr.toJSONString());
        } catch (Throwable ignore) {
        }
    }

    private void addRecent(HomeGameBean bean) {
        if (bean == null || TextUtils.isEmpty(bean.getCode())) return;
        // 去重：移到队首
        for (int i = 0; i < mRecent.size(); i++) {
            HomeGameBean it = mRecent.get(i);
            if (it != null && TextUtils.equals(bean.getCode(), it.getCode())) {
                mRecent.remove(i);
                break;
            }
        }
        mRecent.add(0, bean);
        while (mRecent.size() > RECENT_MAX) {
            mRecent.remove(mRecent.size() - 1);
        }
        persistRecent();
        if (mContentAdapter != null) {
            mContentAdapter.setRecent(mRecent);
        }
    }

    private void clearRecent() {
        mRecent.clear();
        SpUtil.getInstance().removeValue(SP_NG_RECENT);
        if (mContentAdapter != null) {
            mContentAdapter.setRecent(mRecent);
        }
    }

    private void buildPlayTypes() {
        mPlayTypes.clear();
        // NG gameType 约定（按常见文档/习惯：1视讯/2老虎机/3彩票/4体育/5电竞/6捕猎/7棋牌）
        mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("2", "老虎机"));
        mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("1", "真人"));
        mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("7", "棋牌"));
        mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("6", "捕鱼"));
        // 暂时屏蔽：体育/电竞/彩票（当前 NG 未下发该玩法数据，避免用户点进空列表）
        // mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("4", "体育"));
        // mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("5", "电竞"));
        // mPlayTypes.add(new GameHomeCategoryAdapter.CategoryItem("3", "彩票"));
    }

    private void requestGameUrl(String gameCode) {
        if (TextUtils.isEmpty(gameCode)) return;
        if (!CommonAppConfig.getInstance().isLogin()) {
            ToastUtil.show("请先登录后再进入游戏");
            try {
                startActivity(new Intent(mContext, LoginActivity.class));
            } catch (Throwable ignore) {
            }
            return;
        }
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_GAME_URL);
        MainHttpUtil.getGameUrl(gameCode, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info != null && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String url = obj.getString("url");
                        if (!TextUtils.isEmpty(url)) {
                            String hint = obj.getString("hint");
                            GameWebViewActivity.forward(mContext, url, hint);
                            return;
                        }
                    }
                    ToastUtil.show("获取游戏链接失败，请重试");
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    private void showEmpty(boolean show) {
        if (mEmptyView != null) {
            mEmptyView.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (mGameRv != null) {
            mGameRv.setVisibility(show ? View.GONE : View.VISIBLE);
        }
    }

    private void finishRefresh(boolean ok) {
        if (mRefreshLayout != null) {
            mRefreshLayout.finishRefresh(ok);
        }
    }

    private void finishLoadMore(boolean ok) {
        if (mRefreshLayout != null) {
            mRefreshLayout.finishLoadMore(ok);
        }
    }

    private void updateMoreState(int total, int pageNum, int pageSize) {
        boolean hasNext = (pageNum * pageSize) < total;
        if (mRefreshLayout != null) {
            if (!hasNext) {
                mRefreshLayout.setNoMoreData(true);
                mRefreshLayout.finishLoadMoreWithNoMoreData();
            } else {
                mRefreshLayout.setNoMoreData(false);
                mRefreshLayout.finishLoadMore(true);
            }
        }
    }

    private int safeParseInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (Throwable ignore) {
        }
        return def;
    }

    private String mapCategoryLabel(String code) {
        if (TextUtils.isEmpty(code)) return "";
        String c = code.trim().toLowerCase();
        // NG：这里返回的是 platType（厂商/平台）
        if ("ag".equals(c)) return "AG真人";
        if ("allbet".equals(c)) return "欧博真人";
        if ("dg".equals(c)) return "DG真人";
        if ("wm".equals(c)) return "WM真人";
        if ("sexy".equals(c)) return "SEXY真人";
        if ("saba".equals(c)) return "SABA体育";
        if ("cmd".equals(c)) return "CMD体育";
        if ("sbo".equals(c)) return "SBO体育";
        if ("pp".equals(c)) return "PP电子";
        if ("pg".equals(c)) return "PG电子";
        if ("cq9".equals(c)) return "CQ9电子";
        if ("jili".equals(c)) return "JILI电子";
        if ("jdb".equals(c)) return "JDB电子";
        if ("mg".equals(c)) return "MG电子";
        if ("pt".equals(c)) return "PT电子";
        if ("hb".equals(c)) return "HB电子";
        if ("bg".equals(c)) return "BG电子";
        return code.toUpperCase();
    }

    @Override
    protected void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_CATEGORY);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_LIST);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_GAME_URL);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_RECOMMEND);
        super.onDestroy();
    }
}


