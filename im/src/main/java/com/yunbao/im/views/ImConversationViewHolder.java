package com.yunbao.im.views;

import android.content.Context;
import android.text.TextUtils;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.event.FollowEvent;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.im.R;
import com.yunbao.im.activity.ImMsgAtActivity;
import com.yunbao.im.activity.ImMsgCommentActivity;
import com.yunbao.im.activity.ImMsgConcatActivity;
import com.yunbao.im.activity.ImMsgLikeActivity;
import com.yunbao.im.activity.SystemMessageActivity;
import com.yunbao.im.adapter.ImListAdapter;
import com.yunbao.im.bean.ImConUserBean;
import com.yunbao.im.bean.ImConversationBean;
import com.yunbao.im.bean.SystemMessageBean;
import com.yunbao.im.dialog.SystemMessageDialogFragment;
import com.yunbao.im.event.ImMessageRevokeEvent;
import com.yunbao.im.event.ImConversationEvent;
import com.yunbao.im.event.ImUnReadCountEvent;
import com.yunbao.im.event.SystemMsgEvent;
import com.yunbao.im.event.TradeReminderEvent;
import com.yunbao.im.http.ImHttpConsts;
import com.yunbao.im.http.ImHttpUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.ImUnReadCount;
import com.yunbao.im.utils.TradeReminderManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;


/**
 * Created by cxf on 2018/10/24.
 */

public class ImConversationViewHolder extends AbsViewHolder implements View.OnClickListener, ImListAdapter.ActionListener {

    public static final int TYPE_ACTIVITY = 0;
    public static final int TYPE_DIALOG = 1;
    private int mType;
    private View mBtnSystemMsg;
    private RecyclerView mRecyclerView;
    private ImListAdapter mAdapter;
    private ActionListener mActionListener;
    private View mSystemMsgRedPoint;//系统消息的红点
    private TextView mSystemMsgContent;
    private TextView mSystemTime;
    private HttpCallback mSystemMsgCallback;
    private View mBtnBack;
    private String mLiveUid;//主播的uid
    private TextView mRedPointConcat;//联系人
    private TextView mRedPointLike;//赞
    private TextView mRedPointAt;//@我的
    private TextView mRedPointComment;//评论


    public ImConversationViewHolder(Context context, ViewGroup parentView, int type) {
        super(context, parentView, type);
    }

    @Override
    protected void processArguments(Object... args) {
        mType = (int) args[0];
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_im_conversation;
    }

    @Override
    public void init() {
        mRecyclerView = (RecyclerView) findViewById(R.id.recyclerView);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mAdapter = new ImListAdapter(mContext);
        mAdapter.setActionListener(this);
        mRecyclerView.setAdapter(mAdapter);
        mBtnBack = findViewById(R.id.btn_back);
        if (mType == TYPE_ACTIVITY) {
            mBtnBack.setOnClickListener(this);
            mBtnBack.setVisibility(View.VISIBLE);
        } else {
            mBtnBack.setVisibility(View.INVISIBLE);
            // 直播间弹窗模式：去掉白底，让外层的暗色玻璃底生效
            try {
                mContentView.setBackgroundColor(Color.TRANSPARENT);
                View top = findViewById(R.id.top);
                if (top != null) {
                    top.setBackgroundColor(Color.TRANSPARENT);
                }
                // root children: [statusBarPlaceholder, top, divider, recyclerView]
                if (mContentView instanceof ViewGroup) {
                    ViewGroup root = (ViewGroup) mContentView;
                    if (root.getChildCount() >= 3) {
                        View divider = root.getChildAt(2);
                        if (divider != null) {
                            divider.setBackgroundColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_divider));
                        }
                    }
                }
            } catch (Exception ignore) {
            }
        }
        findViewById(R.id.btn_ignore).setOnClickListener(this);
        View headView = mAdapter.getHeadView();
        View groupMore = headView.findViewById(R.id.group_more);
        if (mType == TYPE_DIALOG) {
            groupMore.setVisibility(View.GONE);
        } else {
            mRedPointConcat = headView.findViewById(R.id.red_point_concat);
            mRedPointLike = headView.findViewById(R.id.red_point_like);
            mRedPointAt = headView.findViewById(R.id.red_point_at);
            mRedPointComment = headView.findViewById(R.id.red_point_comment);
            headView.findViewById(R.id.btn_concat).setOnClickListener(this);
            headView.findViewById(R.id.btn_zan).setOnClickListener(this);
            headView.findViewById(R.id.btn_at).setOnClickListener(this);
            headView.findViewById(R.id.btn_comment).setOnClickListener(this);

            ImUnReadCount imUnReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
            showUnReadCount(mRedPointConcat, imUnReadCount.getConcatUnReadCount());
            showUnReadCount(mRedPointLike, imUnReadCount.getLikeUnReadCount());
            showUnReadCount(mRedPointAt, imUnReadCount.getAtUnReadCount());
            showUnReadCount(mRedPointComment, imUnReadCount.getCommentUnReadCount());
        }
        mBtnSystemMsg = headView.findViewById(R.id.btn_system_msg);
        mBtnSystemMsg.setOnClickListener(this);
        mSystemMsgRedPoint = headView.findViewById(R.id.red_point);
        mSystemMsgContent = headView.findViewById(R.id.msg);
        mSystemTime = headView.findViewById(R.id.time);
        mSystemMsgCallback = new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    SystemMessageBean bean = JSON.parseObject(info[0], SystemMessageBean.class);
                    if (mSystemMsgContent != null) {
                        mSystemMsgContent.setText(bean.getContent());
                    }
                    if (mSystemTime != null) {
                        mSystemTime.setText(bean.getAddtime());
                    }
                    if (SpUtil.getInstance().getIntValue(SpUtil.SYSTEM_MSG_COUNT, 0) > 0) {
                        if (mSystemMsgRedPoint != null && mSystemMsgRedPoint.getVisibility() != View.VISIBLE) {
                            mSystemMsgRedPoint.setVisibility(View.VISIBLE);
                        }
                    } else {
                        if (mSystemMsgRedPoint != null && mSystemMsgRedPoint.getVisibility() != View.INVISIBLE) {
                            mSystemMsgRedPoint.setVisibility(View.INVISIBLE);
                        }
                    }
                }
            }
        };
        ImageView avatar = headView.findViewById(R.id.avatar);
        avatar.setImageResource(CommonAppConfig.getInstance().getAppIconRes());
        EventBus.getDefault().register(this);
    }


    private void showUnReadCount(TextView redPointView, String unReadCount) {
        if (redPointView != null) {
            if (!"0".equals(unReadCount)) {
                if (redPointView.getVisibility() != View.VISIBLE) {
                    redPointView.setVisibility(View.VISIBLE);
                }
                redPointView.setText(unReadCount);
            } else {
                if (redPointView.getVisibility() == View.VISIBLE) {
                    redPointView.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public void release() {
        EventBus.getDefault().unregister(this);
        mActionListener = null;
        ImHttpUtil.cancel(ImHttpConsts.GET_SYSTEM_MESSAGE_LIST);
        ImHttpUtil.cancel(ImHttpConsts.GET_IM_USER_INFO);
    }

    public void setLiveUid(String liveUid) {
        mLiveUid = liveUid;
    }

    public void loadData() {
        getSystemMessageList();
        // 始终确保“交易提醒”入口存在（即使私信开关关闭/会话列表为空）
        ensureTradeEntry();
        if (!CommonAppConfig.getInstance().isPrivateMsgSwitchOpen()) {
            return;
        }
        ImMessageUtil.getInstance().getConversationList(new CommonCallback<List<ImConversationBean>>() {
            @Override
            public void callback(final List<ImConversationBean> conBeanList) {
                // 自研 IM 可能暂未实现会话列表：必须清空旧数据，避免残留空 uid 会话
                if (conBeanList == null || conBeanList.isEmpty()) {
                    if (mRecyclerView != null && mAdapter != null) {
                        List<ImConUserBean> empty = new ArrayList<>();
                        addOrReplaceTradeEntry(empty);
                        mAdapter.setList(empty);
                    } else {
                        ensureTradeEntry();
                    }
                    return;
                }
                // 若自研 IM 已返回对方资料（peer_name/peer_avatar），则无需再走 appapi 的 User.GetUidsInfo
                boolean canBuildLocal = false;
                if (conBeanList != null && !conBeanList.isEmpty()) {
                    canBuildLocal = true;
                    for (ImConversationBean b : conBeanList) {
                        if (b == null) continue;
                        String uid = b.getUserID();
                        if (TextUtils.isEmpty(uid) || "0".equals(uid)) {
                            canBuildLocal = false;
                            break;
                        }
                        if (TextUtils.isEmpty(b.getPeerName()) && TextUtils.isEmpty(b.getPeerAvatar())) {
                            canBuildLocal = false;
                            break;
                        }
                    }
                }
                if (canBuildLocal) {
                    List<ImConUserBean> conUserList = new ArrayList<>();
                    for (ImConversationBean conBean : conBeanList) {
                        if (conBean == null) continue;
                        String uid = conBean.getUserID();
                        if (TextUtils.isEmpty(uid) || "0".equals(uid)) continue;
                        ImConUserBean u = new ImConUserBean();
                        u.setId(uid);
                        u.setUserNiceName(conBean.getPeerName());
                        // 头像优先 thumb
                        u.setAvatar(conBean.getPeerAvatar());
                        u.setAvatarThumb(conBean.getPeerAvatar());
                        u.setConBean(conBean);
                        conUserList.add(u);
                    }
                    Collections.sort(conUserList, new Comparator<ImConUserBean>() {
                        @Override
                        public int compare(ImConUserBean bean1, ImConUserBean bean2) {
                            if (bean1.isAnchorItem()) {
                                return -1;
                            } else if (bean2.isAnchorItem()) {
                                return 1;
                            }
                            if (Constants.TRADE_ORDER.equals(bean1.getId())) {
                                return -1;
                            } else if (Constants.TRADE_ORDER.equals(bean2.getId())) {
                                return 1;
                            }
                            if (Constants.MALL_GOODS_ORDER.equals(bean1.getConUserId())) {
                                return -1;
                            } else if (Constants.MALL_GOODS_ORDER.equals(bean2.getConUserId())) {
                                return 1;
                            }
                            return (int) (bean2.getMsgTime() - bean1.getMsgTime());
                        }
                    });
                    if (mRecyclerView != null && mAdapter != null) {
                        addOrReplaceTradeEntry(conUserList);
                        mAdapter.setList(conUserList);
                    } else {
                        ensureTradeEntry();
                    }
                    return;
                }

                //是否需要添加一个主播的会话
                final boolean needShowAnchorItem = mType == TYPE_DIALOG
                        && !TextUtils.isEmpty(mLiveUid)
                        && !mLiveUid.equals(CommonAppConfig.getInstance().getUid());
                //主播的会话是否存在
                boolean hasAnchorItem = false;
                if (needShowAnchorItem) {
                    for (ImConversationBean bean : conBeanList) {
                        if (bean.getUserID().equals(mLiveUid)) {
                            hasAnchorItem = true;
                            break;
                        }
                    }
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0, size = conBeanList.size(); i < size; i++) {
                    String uid = conBeanList.get(i) != null ? conBeanList.get(i).getUserID() : "";
                    if (TextUtils.isEmpty(uid) || "0".equals(uid)) {
                        continue;
                    }
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(uid);
                }
                if (needShowAnchorItem && !hasAnchorItem) {
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(mLiveUid);
                }
                String uids = sb.toString();
                if (TextUtils.isEmpty(uids)) {
                    if (mRecyclerView != null && mAdapter != null) {
                        List<ImConUserBean> empty = new ArrayList<>();
                        addOrReplaceTradeEntry(empty);
                        mAdapter.setList(empty);
                    } else {
                        ensureTradeEntry();
                    }
                    return;
                }
                ImHttpUtil.getImUserInfo(uids, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            // info 是 String[]（每项是一个 json object），用 Arrays.toString 解析不稳定，可能生成空 id 的条目
                            List<ImConUserBean> conUserList = new ArrayList<>();
                            try {
                                if (info != null && info.length > 0) {
                                    for (String s : info) {
                                        if (TextUtils.isEmpty(s)) continue;
                                        ImConUserBean b = JSON.parseObject(s, ImConUserBean.class);
                                        if (b != null) {
                                            conUserList.add(b);
                                        }
                                    }
                                }
                            } catch (Exception ignore) {
                            }
                            // 过滤非法 uid（否则点进去 touid 为空，导致“无法发送消息”）
                            for (int i = conUserList.size() - 1; i >= 0; i--) {
                                ImConUserBean b = conUserList.get(i);
                                String id = b != null ? b.getId() : "";
                                if (TextUtils.isEmpty(id) || "0".equals(id)) {
                                    conUserList.remove(i);
                                }
                            }
                            for (ImConUserBean conUserBean : conUserList) {
                                // 兜底：后端返回“用户不存在”时，列表不要展示该文案，统一用 用户+uid
                                try {
                                    if (conUserBean != null) {
                                        String id = conUserBean.getId();
                                        String nn = conUserBean.getUserNiceName();
                                        if (!TextUtils.isEmpty(id) && ("用户不存在".equals(nn) || TextUtils.isEmpty(nn))) {
                                            conUserBean.setUserNiceName("用户" + id);
                                        }
                                    }
                                } catch (Exception ignore) {
                                }
                                if (needShowAnchorItem && conUserBean.getId().equals(mLiveUid)) {
                                    conUserBean.setAnchorItem(true);
                                    conUserBean.setTips(WordUtil.getString(R.string.im_live_anchor_msg));
                                }
                                for (ImConversationBean conBean : conBeanList) {
                                    if (conBean.getUserID().equals(conUserBean.getId())) {
                                        conUserBean.setConBean(conBean);
                                        break;
                                    }
                                }
                            }
                            Collections.sort(conUserList, new Comparator<ImConUserBean>() {
                                @Override
                                public int compare(ImConUserBean bean1, ImConUserBean bean2) {
                                    if (bean1.isAnchorItem()) {
                                        return -1;
                                    } else if (bean2.isAnchorItem()) {
                                        return 1;
                                    }
                                    if (Constants.TRADE_ORDER.equals(bean1.getId())) {
                                        return -1;
                                    } else if (Constants.TRADE_ORDER.equals(bean2.getId())) {
                                        return 1;
                                    }
                                    if (Constants.MALL_GOODS_ORDER.equals(bean1.getConUserId())) {
                                        return -1;
                                    } else if (Constants.MALL_GOODS_ORDER.equals(bean2.getConUserId())) {
                                        return 1;
                                    }
                                    return (int) (bean2.getMsgTime() - bean1.getMsgTime());
                                }
                            });

                            if (mRecyclerView != null && mAdapter != null) {
                                addOrReplaceTradeEntry(conUserList);
                                mAdapter.setList(conUserList);
                            }
                        }
                    }
                });
            }
        });
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_back) {
            if (mActionListener != null) {
                mActionListener.onCloseClick();
            }
        } else if (i == R.id.btn_ignore) {
            ignoreUnReadCount();

        } else if (i == R.id.btn_system_msg) {
            forwardSystemMessage();
        } else if (i == R.id.btn_concat) {
            ImMessageUtil.getInstance().markConversationAsRead(Constants.IM_MSG_CONCAT);
            ImMsgConcatActivity.forward(mContext);
        } else if (i == R.id.btn_zan) {
            ImMessageUtil.getInstance().markConversationAsRead(Constants.IM_MSG_LIKE);
            ImMsgLikeActivity.forward(mContext);
        } else if (i == R.id.btn_at) {
            ImMessageUtil.getInstance().markConversationAsRead(Constants.IM_MSG_AT);
            ImMsgAtActivity.forward(mContext);
        } else if (i == R.id.btn_comment) {
            ImMessageUtil.getInstance().markConversationAsRead(Constants.IM_MSG_COMMENT);
            ImMsgCommentActivity.forward(mContext);
        }

    }

    /**
     * 前往系统消息
     */
    private void forwardSystemMessage() {
        SpUtil.getInstance().setIntValue(SpUtil.SYSTEM_MSG_COUNT, 0);
        EventBus.getDefault().post(new ImUnReadCountEvent());
        if (mSystemMsgRedPoint != null && mSystemMsgRedPoint.getVisibility() == View.VISIBLE) {
            mSystemMsgRedPoint.setVisibility(View.INVISIBLE);
        }
        if (mType == TYPE_ACTIVITY) {
            SystemMessageActivity.forward(mContext);
        } else {
            SystemMessageDialogFragment fragment = new SystemMessageDialogFragment();
            fragment.show(((AbsActivity) mContext).getSupportFragmentManager(), "SystemMessageDialogFragment");
        }
    }

    @Override
    public void onItemClick(final ImConUserBean bean) {
        // 兜底：空 uid 的会话不能进入聊天，否则 touid=0 导致无法发送
        if (bean == null || TextUtils.isEmpty(bean.getId()) || "0".equals(bean.getId())) {
            ToastUtil.show("会话信息异常，请返回刷新");
            return;
        }
        if (bean != null && Constants.TRADE_ORDER.equals(bean.getId())) {
            // 交易提醒入口：清空待处理标记，并交由外层决定跳转（Activity/Dialog）
            TradeReminderManager.clearPending();
            ensureTradeEntry();
            if (mActionListener != null) {
                mActionListener.onItemClick(bean);
            }
            return;
        }
        CommonHttpUtil.getConfig(new HttpCallback() {

            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    if (obj.getIntValue("letter_switch") == 1) {
                        if (bean != null) {
                            ImMessageUtil.getInstance().markConversationAsRead(bean.getId());
                            if (mActionListener != null) {
                                mActionListener.onItemClick(bean);
                            }
                        }
                    } else {
                        ToastUtil.show(R.string.private_msg_close_tip);
                    }
                }
            }
        });

    }

    @Override
    public void onItemDelete(ImConUserBean bean, int size) {
        ImMessageUtil.getInstance().removeConversation(bean.getId());
    }

    public interface ActionListener {
        void onCloseClick();

        void onItemClick(ImConUserBean bean);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(FollowEvent e) {
        if (e != null) {
            if (mAdapter != null) {
                mAdapter.setFollow(e.getToUid(), e.getIsAttention());
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onSystemMsgEvent(SystemMsgEvent e) {
        getSystemMessageList();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImUserMsgEvent(final ImConversationEvent e) {
        String from = e.getFrom();
        //if (Constants.MALL_GOODS_ORDER.equals(from) && CommonAppConfig.getInstance().isTeenagerType()) {
        if (Constants.MALL_GOODS_ORDER.equals(from)) {
            return;
        }
        if (Constants.IM_MSG_CONCAT.equals(from)
                || Constants.IM_MSG_LIKE.equals(from)
                || Constants.IM_MSG_AT.equals(from)
                || Constants.IM_MSG_COMMENT.equals(from)) {
            return;
        }
        if (CommonAppConfig.getInstance().isPrivateMsgSwitchOpen() && mRecyclerView != null && mAdapter != null) {
            int position = mAdapter.getPosition(from);
            if (position < 0) {
                String requsetTag = "getImUserInfo_" + from;
                ImHttpUtil.cancel(requsetTag);
                ImHttpUtil.getImUserInfo(from, requsetTag, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0 && info.length > 0) {
                            ImConUserBean bean = JSON.parseObject(info[0], ImConUserBean.class);
                            bean.setConBean(e.getConBean());
                            mAdapter.insertItem(bean);
                        }
                    }
                });
            } else {
                mAdapter.updateItem(e.getConBean(), position);
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImUnReadCountEvent(ImUnReadCountEvent e) {
        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        if (unReadCount != null) {
            showUnReadCount(mRedPointConcat, unReadCount.getConcatUnReadCount());
            showUnReadCount(mRedPointLike, unReadCount.getLikeUnReadCount());
            showUnReadCount(mRedPointAt, unReadCount.getAtUnReadCount());
            showUnReadCount(mRedPointComment, unReadCount.getCommentUnReadCount());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onTradeReminderEvent(TradeReminderEvent e) {
        ensureTradeEntry();
    }

    private void ensureTradeEntry() {
        if (mAdapter == null) return;
        mAdapter.upsertSpecialItem(TradeReminderManager.buildTradeEntry());
    }

    private void addOrReplaceTradeEntry(List<ImConUserBean> conUserList) {
        if (conUserList == null) return;
        for (int i = conUserList.size() - 1; i >= 0; i--) {
            ImConUserBean b = conUserList.get(i);
            if (b != null && Constants.TRADE_ORDER.equals(b.getId())) {
                conUserList.remove(i);
            }
        }
        conUserList.add(0, TradeReminderManager.buildTradeEntry());
    }

    /**
     * 忽略未读
     */
    private void ignoreUnReadCount() {
        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        String totalUnReadCount =
                unReadCount != null ? unReadCount.getTotalUnReadCount(false) : "0";
        boolean hasSystemMsg = SpUtil.getInstance().getIntValue(SpUtil.SYSTEM_MSG_COUNT, 0) > 0;
        if ("0".equals(totalUnReadCount) && !hasSystemMsg) {
            DialogUitl.showSimpleTipDialog(mContext, WordUtil.getString(R.string.im_msg_ignore_unread_3), true);
            return;
        }
        SpUtil.getInstance().setIntValue(SpUtil.SYSTEM_MSG_COUNT, 0);
        if (mSystemMsgRedPoint != null && mSystemMsgRedPoint.getVisibility() == View.VISIBLE) {
            mSystemMsgRedPoint.setVisibility(View.INVISIBLE);
        }
        ImMessageUtil.getInstance().markAllConversationAsRead();
        if (mAdapter != null) {
            mAdapter.resetAllUnReadCount();
        }
        if ("0".equals(totalUnReadCount)) {
            EventBus.getDefault().post(new ImUnReadCountEvent());
        }
        ToastUtil.show(R.string.im_msg_ignore_unread_2);
    }

    /**
     * 获取系统消息
     */
    private void getSystemMessageList() {
        ImHttpUtil.getSystemMessageList(1, mSystemMsgCallback);
    }


    /**
     * 撤回消息的回调
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImMessageRevokeEvent(ImMessageRevokeEvent e) {
        if (mAdapter != null) {
            mAdapter.onRevokeMessage(e.getMsgId(), e.getToUid(), e.isSelf());
        }
    }


}
