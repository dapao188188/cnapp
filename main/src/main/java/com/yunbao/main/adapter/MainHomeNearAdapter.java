package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.main.R;
import com.yunbao.main.utils.MainIconUtil;

/**
 * Created by cxf on 2018/9/26.
 */

public class MainHomeNearAdapter extends RefreshAdapter<LiveBean> {

    private static final int HEAD = 0;
    private static final int NEAR = 1;

    private String avatarThumb;
    //聊天室Item点击事件
    private final View.OnClickListener mOnEnterChatRoomClickListener;

    private View mHeadView;

    public MainHomeNearAdapter(Context context) {
        super(context);
        mHeadView = mInflater.inflate(R.layout.item_main_home_near_head, null, false);
        mHeadView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String userBeanJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (!TextUtils.isEmpty(userBeanJson)) {
            UserBean mUserBean = JSON.parseObject(userBeanJson, UserBean.class);
            avatarThumb = mUserBean.getAvatarThumb();
        }

        mOnEnterChatRoomClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mOnItemClickListener != null) {
                    int position = (int) v.getTag(v.getId());
                    mOnItemClickListener.onItemClick(mList.get(position), position);
                }
            }
        };

    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0) {
            return HEAD;
        }
        return NEAR;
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
        }
        View itemView = mInflater.inflate(R.layout.item_main_near_near, parent, false);
        return new Vh(itemView, mOnEnterChatRoomClickListener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        if (vh instanceof MainHomeNearAdapter.Vh) {
            ((MainHomeNearAdapter.Vh) vh).setData(mList.get(position), position);
        }
    }

    public View getHeadView() {
        return mHeadView;
    }

    class HeadVh extends RecyclerView.ViewHolder {

        public HeadVh(View itemView) {
            super(itemView);
        }

    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mAvatar;
        TextView mTitle;
        TextView mDistance;
        ImageView mType;
        TextView tv_enter;
        ImageView level_anchor;
        TextView mNum;
        TextView followNum;

        //聊天室Item点击事件
        private View.OnClickListener mOnEnterChatRoomClickListener;

        public Vh(View itemView, View.OnClickListener onClickListener) {
            super(itemView);
            mOnEnterChatRoomClickListener = onClickListener;

            tv_enter = itemView.findViewById(R.id.tv_enter);
            mAvatar = itemView.findViewById(R.id.avatar);
            mTitle = itemView.findViewById(R.id.title);
            mDistance = itemView.findViewById(R.id.distance);
            mType = itemView.findViewById(R.id.type);
            level_anchor = itemView.findViewById(R.id.level_anchor);
            mNum = (TextView) itemView.findViewById(R.id.num);
            followNum = (TextView) itemView.findViewById(R.id.follow_num);
        }

        void setData(LiveBean bean, int position) {
            if (bean.isMySelf()){
                mTitle.setText("我的房间");
                level_anchor.setVisibility(View.GONE);
                ImgLoader.display(mContext,avatarThumb, mAvatar);
                String userBeanJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
                if (!TextUtils.isEmpty(userBeanJson)) {
                    JSONObject obj = JSON.parseObject(userBeanJson);
                    UserBean u = JSON.toJavaObject(obj, UserBean.class);
                    bean.setFollowNum(u.getFans());
                    bean.setNums("0");
                }
            }else {
                level_anchor.setVisibility(View.VISIBLE);
                try {
                    LevelBean anchorLevelBean = CommonAppConfig.getInstance().getAnchorLevel(bean.getLevelAnchor());
                    ImgLoader.display(mContext, anchorLevelBean.getThumb(), level_anchor);
                    ImgLoader.display(mContext,bean.getAvatar(), mAvatar);
                } catch (Exception e){
                    LogUtil.e(e.getMessage());
                }

                if (TextUtils.isEmpty(bean.getTitle())) {
                    mTitle.setText(bean.getUserNiceName());
                } else {
                    mTitle.setText(bean.getTitle());
                }
            }
            mDistance.setText(bean.getDistance());
            mType.setImageResource(MainIconUtil.getLiveTypeIcon(bean.getType()));

            mNum.setText(bean.getNums());
            followNum.setText(String.format("%s  Seguidores", bean.getFollowNum()));

            tv_enter.setTag(tv_enter.getId(), position);
            tv_enter.setOnClickListener(mOnEnterChatRoomClickListener);

            itemView.setTag(itemView.getId(), position);
            itemView.setOnClickListener(mOnEnterChatRoomClickListener);
        }
    }

}