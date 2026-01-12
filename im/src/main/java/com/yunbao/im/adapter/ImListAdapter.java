package com.yunbao.im.adapter;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.custom.ItemSlideHelper;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.CommonIconUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.R;
import com.yunbao.im.bean.ImConUserBean;
import com.yunbao.im.bean.ImConversationBean;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Created by cxf on 2018/10/24.
 */

public class ImListAdapter extends RecyclerView.Adapter implements ItemSlideHelper.Callback {

    private static final int HEAD = -1;
    private static final int ANCHOR = -2;
    private Context mContext;
    private RecyclerView mRecyclerView;
    private List<ImConUserBean> mList;
    private LayoutInflater mInflater;
    private View.OnClickListener mOnClickListener;
    private View.OnClickListener mOnDeleteClickListener;
    private ActionListener mActionListener;
    private View mHeadView;

    public ImListAdapter(Context context) {
        mContext = context;
        mList = new ArrayList<>();
        mList.add(new ImConUserBean());
        mInflater = LayoutInflater.from(context);
        mHeadView = mInflater.inflate(R.layout.item_im_list_head, null, false);
        mHeadView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tag = v.getTag();
                if (tag != null) {
                    int position = (int) tag;
                    ImConUserBean bean = mList.get(position);
                    if (bean.getUnReadCount() != 0) {
                        bean.setUnReadCount(0);
                        notifyItemChanged(position, Constants.PAYLOAD);
                    }
                    if (mActionListener != null) {
                        mActionListener.onItemClick(bean);
                    }
                }
            }
        };
        mOnDeleteClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tag = v.getTag();
                if (tag != null) {
                    int position = (int) tag;
                    ImConUserBean bean = mList.get(position);
                    removeItem(position);
                    if (mActionListener != null) {
                        mActionListener.onItemDelete(bean, mList.size());
                    }
                }
            }
        };
    }

    public View getHeadView() {
        return mHeadView;
    }

    public void setList(List<ImConUserBean> list) {
        // 必须支持空列表刷新：否则会保留旧数据（可能包含空 uid 的脏会话），导致点进聊天 touid 为空
            mList.clear();
        mList.add(new ImConUserBean()); // head
        if (list != null && !list.isEmpty()) {
            for (ImConUserBean b : list) {
                if (b == null) continue;
                String id = b.getId();
                if (TextUtils.isEmpty(id) || "0".equals(id)) {
                    continue;
                }
                mList.add(b);
            }
        }
            notifyDataSetChanged();
    }

    public void setFollow(String toUid, int attent) {
        if (!TextUtils.isEmpty(toUid)) {
            for (ImConUserBean bean : mList) {
                if (toUid.equals(bean.getId())) {
                    bean.setAttent(attent);
                    break;
                }
            }
        }
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    /**
     * 插入或更新一个“特殊入口”item（如：商城订单、交易提醒）。
     * 仅更新该条目，不影响其它会话列表。
     */
    public void upsertSpecialItem(ImConUserBean bean) {
        if (bean == null || TextUtils.isEmpty(bean.getId())) {
            return;
        }
        int pos = getPosition(bean.getId());
        if (pos > 0) {
            try {
                // 用新的 bean 覆盖旧的数据（保持位置不变）
                mList.set(pos, bean);
                notifyItemChanged(pos, Constants.PAYLOAD);
                return;
            } catch (Exception ignore) {
            }
        }
        insertItem(bean);
    }

    private void removeItem(int position) {
        mList.remove(position);
        notifyItemRemoved(position);
        notifyItemRangeChanged(position, mList.size());
    }

    public int getPosition(String uid) {
        for (int i = 1, size = mList.size(); i < size; i++) {
            if (mList.get(i).getId().equals(uid)) {
                return i;
            }
        }
        return -1;
    }

    public void updateItem(ImConversationBean conBean, int position) {
        if (position >= 0 && position < mList.size()) {
            ImConUserBean bean = mList.get(position);
            if (bean != null) {
                bean.setConBean(conBean);
                notifyItemChanged(position, Constants.PAYLOAD);
            }
        }
    }

    public void insertItem(ImConUserBean bean) {
        // 兜底：过滤脏数据（空 uid），否则会出现“对方uid为空无法发送”
        if (bean == null || TextUtils.isEmpty(bean.getId()) || "0".equals(bean.getId())) {
            return;
        }
        if (Constants.MALL_GOODS_ORDER.equals(bean.getId()) || Constants.TRADE_ORDER.equals(bean.getId())) {
            mList.add(bean);
            Collections.sort(mList, new Comparator<ImConUserBean>() {
                @Override
                public int compare(ImConUserBean o1, ImConUserBean o2) {
                    if (Constants.TRADE_ORDER.equals(o1.getId())) {
                        return -1;
                    } else if (Constants.TRADE_ORDER.equals(o2.getId())) {
                        return 1;
                    }
                    if (Constants.MALL_GOODS_ORDER.equals(o1.getId())) {
                        return -1;
                    } else if (Constants.MALL_GOODS_ORDER.equals(o2.getId())) {
                        return 1;
                    }
                    return 0;
                }
            });
            notifyDataSetChanged();
        } else {
            int position = mList.size();
            mList.add(bean);
            notifyItemInserted(position);
        }
    }

    public void resetAllUnReadCount() {
        if (mList != null && mList.size() > 0) {
            for (ImConUserBean bean : mList) {
                bean.setUnReadCount(0);
            }
            notifyDataSetChanged();
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0) {
            return HEAD;
        } else if (mList.get(position).isAnchorItem()) {
            return ANCHOR;
        }
        return 0;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == HEAD) {
            ViewParent viewParent = mHeadView.getParent();
            if (viewParent != null) {
                ((ViewGroup) viewParent).removeView(mHeadView);
            }
            HeadVh headVh = new HeadVh(mHeadView);
            headVh.setIsRecyclable(false);
            return headVh;
        } else if (viewType == ANCHOR) {
            return new AnchorVh(mInflater.inflate(R.layout.item_im_list_anchor, parent, false));
        }
        return new Vh(mInflater.inflate(R.layout.item_im_list, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position, @NonNull List payloads) {
        Object payload = payloads.size() > 0 ? payloads.get(0) : null;
        if (vh instanceof Vh) {
            ((Vh) vh).setData(mList.get(position), position, payload);
        } else if (vh instanceof AnchorVh) {
            ((AnchorVh) vh).setData(mList.get(position), position, payload);
        }
    }


    @Override
    public int getItemCount() {
        return mList.size();
    }


    class HeadVh extends RecyclerView.ViewHolder {

        public HeadVh(View itemView) {
            super(itemView);
        }
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mAvatar;
        TextView mName;
        ImageView mSex;
        ImageView mLevel;
        TextView mMsg;
        TextView mTime;
        View mBtnDelete;
        TextView mRedPoint;

        public Vh(View itemView) {
            super(itemView);
            mAvatar = (ImageView) itemView.findViewById(R.id.avatar);
            mName = (TextView) itemView.findViewById(R.id.name);
            mSex = (ImageView) itemView.findViewById(R.id.sex);
            mLevel = (ImageView) itemView.findViewById(R.id.level);
            mMsg = (TextView) itemView.findViewById(R.id.msg);
            mTime = (TextView) itemView.findViewById(R.id.time);
            mRedPoint = (TextView) itemView.findViewById(R.id.red_point);
            mBtnDelete = itemView.findViewById(R.id.btn_delete);
            itemView.setOnClickListener(mOnClickListener);
            mBtnDelete.setOnClickListener(mOnDeleteClickListener);
        }

        void setData(ImConUserBean bean, int position, Object payload) {
            itemView.setTag(position);
            mBtnDelete.setTag(position);
            if (payload == null) {
                if (Constants.TRADE_ORDER.equals(bean.getId())) {
                    mAvatar.setImageResource(R.mipmap.ic_system_message);
                } else {
                    // 兜底：部分接口只返回 avatar_thumb，不返回 avatar，导致消息列表头像为空
                    String avatar = bean.getAvatar();
                    if (TextUtils.isEmpty(avatar)) {
                        avatar = bean.getAvatarThumb();
                    }
                    if (TextUtils.isEmpty(avatar)) {
                        mAvatar.setImageResource(CommonAppConfig.getInstance().getAppIconRes());
                    } else {
                        ImgLoader.display(mContext, avatar, mAvatar);
                    }
                }
                String name = bean.getUserNiceName();
                if (TextUtils.isEmpty(name)) {
                    String uid = bean.getId();
                    name = TextUtils.isEmpty(uid) ? "-" : ("用户" + uid);
                }
                mName.setText(name);
                if (Constants.MALL_GOODS_ORDER.equals(bean.getId()) || Constants.TRADE_ORDER.equals(bean.getId())) {
                    mSex.setImageDrawable(null);
                    mLevel.setImageDrawable(null);
                } else {
                    mSex.setImageResource(CommonIconUtil.getSexIcon(bean.getSex()));
                    LevelBean levelBean = CommonAppConfig.getInstance().getLevel(bean.getLevel());
                    if (levelBean != null) {
                        ImgLoader.display(mContext, levelBean.getThumb(), mLevel);
                    }
                }
            }
            mMsg.setText(bean.getLastMsgString());
            mTime.setText(bean.getMsgTimeString());
            if (bean.getUnReadCount() > 0) {
                if (mRedPoint.getVisibility() != View.VISIBLE) {
                    mRedPoint.setVisibility(View.VISIBLE);
                }
                mRedPoint.setText(String.valueOf(bean.getUnReadCount()));
            } else {
                if (mRedPoint.getVisibility() == View.VISIBLE) {
                    mRedPoint.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    class AnchorVh extends RecyclerView.ViewHolder {

        ImageView mAvatar;
        TextView mName;
        ImageView mSex;
        ImageView mLevel;
        TextView mMsg;
        TextView mTime;
        TextView mRedPoint;
        View mBtnPriChat;

        public AnchorVh(View itemView) {
            super(itemView);
            mAvatar = (ImageView) itemView.findViewById(R.id.avatar);
            mName = (TextView) itemView.findViewById(R.id.name);
            mSex = (ImageView) itemView.findViewById(R.id.sex);
            mLevel = (ImageView) itemView.findViewById(R.id.level);
            mMsg = (TextView) itemView.findViewById(R.id.msg);
            mTime = (TextView) itemView.findViewById(R.id.time);
            mRedPoint = (TextView) itemView.findViewById(R.id.red_point);
            mBtnPriChat = itemView.findViewById(R.id.btn_pri_chat);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(ImConUserBean bean, int position, Object payload) {
            itemView.setTag(position);
            if (payload == null) {
                String avatar = bean.getAvatar();
                if (TextUtils.isEmpty(avatar)) {
                    avatar = bean.getAvatarThumb();
                }
                if (TextUtils.isEmpty(avatar)) {
                    mAvatar.setImageResource(CommonAppConfig.getInstance().getAppIconRes());
                } else {
                    ImgLoader.display(mContext, avatar, mAvatar);
                }
                String name = bean.getUserNiceName();
                if (TextUtils.isEmpty(name)) {
                    String uid = bean.getId();
                    name = TextUtils.isEmpty(uid) ? "-" : ("用户" + uid);
                }
                mName.setText(name);
                mSex.setImageResource(CommonIconUtil.getSexIcon(bean.getSex()));
                LevelBean levelBean = CommonAppConfig.getInstance().getLevel(bean.getLevel());
                if (levelBean != null) {
                    ImgLoader.display(mContext, levelBean.getThumb(), mLevel);
                }
            }
            mMsg.setText(bean.getLastMsgString());
            if (bean.isHasConversation()) {
                if (mBtnPriChat.getVisibility() == View.VISIBLE) {
                    mBtnPriChat.setVisibility(View.INVISIBLE);
                }
                mTime.setText(bean.getMsgTimeString());
                if (bean.getUnReadCount() > 0) {
                    if (mRedPoint.getVisibility() != View.VISIBLE) {
                        mRedPoint.setVisibility(View.VISIBLE);
                    }
                    mRedPoint.setText(String.valueOf(bean.getUnReadCount()));
                } else {
                    if (mRedPoint.getVisibility() == View.VISIBLE) {
                        mRedPoint.setVisibility(View.INVISIBLE);
                    }
                }
            } else {
                mTime.setText(null);
                if (mRedPoint.getVisibility() == View.VISIBLE) {
                    mRedPoint.setVisibility(View.INVISIBLE);
                }
                if (mBtnPriChat.getVisibility() != View.VISIBLE) {
                    mBtnPriChat.setVisibility(View.VISIBLE);
                }
            }
        }
    }


    @Override
    public void onAttachedToRecyclerView(RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        mRecyclerView = recyclerView;
        mRecyclerView.addOnItemTouchListener(new ItemSlideHelper(mContext, this));
    }


    @Override
    public int getHorizontalRange(RecyclerView.ViewHolder vh) {
        if (vh instanceof HeadVh || vh instanceof AnchorVh) {
            return 0;
        }
        return DpUtil.dp2px(60);
    }

    @Override
    public RecyclerView.ViewHolder getChildViewHolder(View childView) {
        if (mRecyclerView != null && childView != null) {
            return mRecyclerView.getChildViewHolder(childView);
        }
        return null;
    }

    @Override
    public View findTargetView(float x, float y) {
        return mRecyclerView.findChildViewUnder(x, y);
    }

    @Override
    public boolean useLeftScroll() {
        return true;
    }

    @Override
    public void onLeftScroll(RecyclerView.ViewHolder holder) {

    }

    public interface ActionListener {

        void onItemClick(ImConUserBean bean);

        void onItemDelete(ImConUserBean bean, int size);
    }


    public void onRevokeMessage(String msgId, String toUid, boolean self) {
        if (!TextUtils.isEmpty(toUid)) {
            for (int i = 0, size = mList.size(); i < size; i++) {
                ImConUserBean bean = mList.get(i);
                if (toUid.equals(bean.getId())) {
                    if (bean.getLastMsgId() .equals(msgId) ) {
                        bean.setTips(self ? WordUtil.getString(R.string.chat_msg_prompt_0) : WordUtil.getString(R.string.chat_msg_prompt_1));
                        notifyItemChanged(i, Constants.PAYLOAD);
                    }
                    break;
                }
            }
        }
    }

}
