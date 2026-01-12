package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.FloatWindowHelper;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.FollowGridAdapter;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.presenter.CheckLivePresenter;
import com.yunbao.live.bean.SearchUserBean;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by 云豹科技 on 2022/5/31.
 */
public class LiveFollowActivity extends AbsActivity implements OnItemClickListener<SearchUserBean> {


    private CommonRefreshView mRefreshView;
    private CheckLivePresenter mCheckLivePresenter;
    private FollowGridAdapter mAdapter;

    private EditText mEtSearch;
    private TextView mBtnClear;

    private final List<SearchUserBean> mAllLoaded = new ArrayList<>();
    private final Map<String, LiveBean> mLiveMap = new HashMap<>();
    private String mKeyword = "";
    private boolean mLoadingLiveMap;

    public static void forward(Context context) {
        context.startActivity(new Intent(context, LiveFollowActivity.class));
    }


    @Override
    protected int getLayoutId() {
        return R.layout.activity_live_follow;
    }


    @Override
    protected void main() {
        setTitle("我的关注");

        mEtSearch = findViewById(R.id.et_search);
        mBtnClear = findViewById(R.id.btn_clear);
        if (mBtnClear != null) {
            mBtnClear.setOnClickListener(v -> {
                if (mEtSearch != null) {
                    mEtSearch.setText("");
                }
            });
        }
        if (mEtSearch != null) {
            mEtSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    mKeyword = s != null ? s.toString().trim() : "";
                    if (mBtnClear != null) {
                        mBtnClear.setVisibility(TextUtils.isEmpty(mKeyword) ? View.GONE : View.VISIBLE);
                    }
                    applyFilter();
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }

        mRefreshView = (CommonRefreshView) findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_live_follow);
        mRefreshView.setLayoutManager(new GridLayoutManager(mContext, 3, GridLayoutManager.VERTICAL, false));
        ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 10, 10);
        decoration.setOnlySetItemOffsetsButNoDraw(true);
        mRefreshView.setItemDecoration(decoration);
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<SearchUserBean>() {
            @Override
            public RefreshAdapter<SearchUserBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new FollowGridAdapter(mContext);
                    mAdapter.setOnItemClickListener(LiveFollowActivity.this);
                    mAdapter.setLiveMap(mLiveMap);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                // 我的关注（包含未开播用户）
                MainHttpUtil.getFollowList(CommonAppConfig.getInstance().getUid(), p, callback);
            }

            @Override
            public List<SearchUserBean> processData(String[] info) {
                return JSON.parseArray(Arrays.toString(info), SearchUserBean.class);
            }

            @Override
            public void onRefreshSuccess(List<SearchUserBean> adapterItemList, int allItemCount) {
                mAllLoaded.clear();
                if (adapterItemList != null) {
                    mAllLoaded.addAll(adapterItemList);
                }
                applyFilter();
                ensureLiveMapLoaded();
            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<SearchUserBean> loadItemList, int loadItemCount) {
                if (loadItemList != null) {
                    mAllLoaded.addAll(loadItemList);
                }
                applyFilter();
                ensureLiveMapLoaded();
            }

            @Override
            public void onLoadMoreFailure() {

            }
        });

    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    public void onItemClick(SearchUserBean user, int position) {
        if (user == null) {
            return;
        }
        LiveBean liveBean = mLiveMap.get(user.getId());
        if (liveBean != null && !TextUtils.isEmpty(liveBean.getStream())) {
            if (!FloatWindowHelper.checkVoice(true)) {
                return;
            }
            if (mCheckLivePresenter == null) {
                mCheckLivePresenter = new CheckLivePresenter(mContext);
            }
            mCheckLivePresenter.watchLive(liveBean);
        } else {
            // 灰色头像：不直接进私信，先尝试进入“主播聊天室(语音/直播间)”
            tryEnterAnchorChatRoom(user);
        }
    }

    private void tryEnterAnchorChatRoom(SearchUserBean user) {
        if (user == null || TextUtils.isEmpty(user.getId())) {
            return;
        }
        // 先拉一次 liveInfo：即使列表里没标记“在播”，也可能实际在语音聊天室/直播间
        LiveHttpUtil.getLiveInfo(user.getId(), new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0 && !TextUtils.isEmpty(info[0])) {
                    try {
                        LiveBean liveBean = JSON.parseObject(info[0], LiveBean.class);
                        if (liveBean != null && !TextUtils.isEmpty(liveBean.getStream())) {
                            if (!FloatWindowHelper.checkVoice(true)) {
                                return;
                            }
                            if (mCheckLivePresenter == null) {
                                mCheckLivePresenter = new CheckLivePresenter(mContext);
                            }
                            mCheckLivePresenter.watchLive(liveBean);
                            return;
                        }
                    } catch (Exception ignore) {
                    }
                }
                // 确实不在房间：只提示，不再跳转私信（按产品要求：离线头像进入主播聊天室）
                ToastUtil.show(TextUtils.isEmpty(msg) ? "主播暂未开启聊天室" : msg);
            }
        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    private void applyFilter() {
        if (mAdapter == null) {
            return;
        }
        if (TextUtils.isEmpty(mKeyword)) {
            mAdapter.refreshData(mAllLoaded);
            mAdapter.setLiveMap(mLiveMap);
            return;
        }
        String key = mKeyword;
        String lowerKey = key.toLowerCase();
        List<SearchUserBean> filtered = new ArrayList<>();
        for (SearchUserBean u : mAllLoaded) {
            if (u == null) {
                continue;
            }
            String uid = u.getId();
            String name = u.getUserNiceName();
            if ((!TextUtils.isEmpty(uid) && uid.contains(key)) ||
                    (!TextUtils.isEmpty(name) && name.toLowerCase().contains(lowerKey))) {
                filtered.add(u);
            }
        }
        mAdapter.refreshData(filtered);
        mAdapter.setLiveMap(mLiveMap);
    }

    private void ensureLiveMapLoaded() {
        if (mLoadingLiveMap) {
            return;
        }
        mLoadingLiveMap = true;
        mLiveMap.clear();
        // 拉取关注的正在直播列表（分页直到空）；先视频 live_type=0，再语音 live_type=1
        loadLiveMapPage(0, 1, () -> loadLiveMapPage(1, 1, () -> {
            mLoadingLiveMap = false;
            if (mAdapter != null) {
                mAdapter.setLiveMap(mLiveMap);
            }
        }));
    }

    private void loadLiveMapPage(int liveType, int p, Runnable done) {
        if (p > 50) {
            if (done != null) {
                done.run();
            }
            return;
        }
        MainHttpUtil.getFollow(p, liveType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        List<LiveBean> list = JSON.parseArray(obj.getString("list"), LiveBean.class);
                        if (list != null && !list.isEmpty()) {
                            for (LiveBean b : list) {
                                if (b != null && !TextUtils.isEmpty(b.getUid()) && !TextUtils.isEmpty(b.getStream())) {
                                    mLiveMap.put(b.getUid(), b);
                                }
                            }
                            loadLiveMapPage(liveType, p + 1, done);
                            return;
                        }
                    } catch (Exception ignore) {
                    }
                }
                if (done != null) {
                    done.run();
                }
            }

            @Override
            public void onError() {
                if (done != null) {
                    done.run();
                }
            }
        });
    }

    @Override
    public void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.GET_FOLLOW);
        MainHttpUtil.cancel(MainHttpConsts.GET_FOLLOW_LIST);
        if (mCheckLivePresenter != null) {
            mCheckLivePresenter.cancel();
        }
        super.onDestroy();

    }

}
