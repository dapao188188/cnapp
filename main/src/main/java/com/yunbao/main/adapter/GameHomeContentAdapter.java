package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.main.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 游戏大厅内容流（娱乐城大厅风格）：
 * - 最近玩（横向）
 * - 热门推荐（横向，支持“换一批”）
 * - 全部游戏（网格）
 */
public class GameHomeContentAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VT_RECENT = 1;
    private static final int VT_RECOMMEND = 2;
    private static final int VT_GAME = 3;

    private final Context mContext;

    private final List<HomeGameBean> mRecent = new ArrayList<>();
    private final List<HomeGameBean> mRecommendAll = new ArrayList<>();
    private final List<HomeGameBean> mRecommendShow = new ArrayList<>();
    private final List<HomeGameBean> mGames = new ArrayList<>();

    private int mRecommendCursor = 0;
    private int mRecommendPageSize = 12;

    private OnItemClickListener<HomeGameBean> mGameClick;
    private Runnable mOnClearRecent;
    private Runnable mOnShuffleRecommend;

    public GameHomeContentAdapter(Context context) {
        mContext = context;
    }

    public void setOnGameClick(OnItemClickListener<HomeGameBean> l) {
        mGameClick = l;
    }

    public void setOnClearRecent(Runnable r) {
        mOnClearRecent = r;
    }

    public void setOnShuffleRecommend(Runnable r) {
        mOnShuffleRecommend = r;
    }

    public void setRecent(List<HomeGameBean> list) {
        mRecent.clear();
        if (list != null) mRecent.addAll(list);
        notifyDataSetChanged();
    }

    public void setRecommendAll(List<HomeGameBean> list) {
        mRecommendAll.clear();
        if (list != null) mRecommendAll.addAll(list);
        // 默认展示第一页
        buildRecommendShow(true);
        notifyDataSetChanged();
    }

    public void shuffleRecommendOnce() {
        // 轮播“换一批”：从 recommendAll 中取下一段
        buildRecommendShow(false);
        notifyDataSetChanged();
        if (mOnShuffleRecommend != null) {
            mOnShuffleRecommend.run();
        }
    }

    private void buildRecommendShow(boolean resetCursor) {
        if (resetCursor) {
            mRecommendCursor = 0;
        }
        mRecommendShow.clear();
        if (mRecommendAll.isEmpty()) return;

        int n = mRecommendAll.size();
        int size = Math.min(mRecommendPageSize, n);
        // 如果不足一页，直接展示全部
        if (n <= size) {
            mRecommendShow.addAll(mRecommendAll);
            return;
        }
        // 从 cursor 起取一段，不够则从头补齐
        for (int i = 0; i < size; i++) {
            int idx = (mRecommendCursor + i) % n;
            mRecommendShow.add(mRecommendAll.get(idx));
        }
        mRecommendCursor = (mRecommendCursor + size) % n;
    }

    public void setGames(List<HomeGameBean> list) {
        mGames.clear();
        if (list != null) mGames.addAll(list);
        notifyDataSetChanged();
    }

    public boolean isSection(int position) {
        int recentCount = mRecent.isEmpty() ? 0 : 1;
        int recCount = mRecommendShow.isEmpty() ? 0 : 1;
        return position < (recentCount + recCount);
    }

    public int getSpanSize(int position, int spanCount) {
        return isSection(position) ? spanCount : 1;
    }

    @Override
    public int getItemViewType(int position) {
        int pos = 0;
        if (!mRecent.isEmpty()) {
            if (position == pos) return VT_RECENT;
            pos++;
        }
        if (!mRecommendShow.isEmpty()) {
            if (position == pos) return VT_RECOMMEND;
            pos++;
        }
        return VT_GAME;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VT_RECENT || viewType == VT_RECOMMEND) {
            View v = LayoutInflater.from(mContext).inflate(R.layout.item_game_home_section, parent, false);
            return new SectionVh(v);
        }
        View v = LayoutInflater.from(mContext).inflate(R.layout.item_game_home_game, parent, false);
        return new GameVh(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int vt = getItemViewType(position);
        if (vt == VT_RECENT) {
            ((SectionVh) holder).bindRecent(mRecent);
            return;
        }
        if (vt == VT_RECOMMEND) {
            ((SectionVh) holder).bindRecommend(mRecommendShow);
            return;
        }
        // game item
        int gameIndex = position - (mRecent.isEmpty() ? 0 : 1) - (mRecommendShow.isEmpty() ? 0 : 1);
        if (gameIndex < 0 || gameIndex >= mGames.size()) return;
        ((GameVh) holder).bind(mGames.get(gameIndex), gameIndex);
    }

    @Override
    public int getItemCount() {
        int c = 0;
        if (!mRecent.isEmpty()) c++;
        if (!mRecommendShow.isEmpty()) c++;
        c += mGames.size();
        return c;
    }

    /**
     * 头部 section：内部横向列表
     */
    class SectionVh extends RecyclerView.ViewHolder {
        TextView title;
        TextView action;
        RecyclerView rv;
        GameHomeMiniGameAdapter adapter;

        public SectionVh(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_section_title);
            action = itemView.findViewById(R.id.tv_section_action);
            rv = itemView.findViewById(R.id.rv_section_list);
            rv.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
            rv.setNestedScrollingEnabled(false);
            adapter = new GameHomeMiniGameAdapter(mContext, new ArrayList<>());
            adapter.setOnItemClickListener((bean, pos) -> {
                if (mGameClick != null) {
                    mGameClick.onItemClick(bean, pos);
                }
            });
            rv.setAdapter(adapter);
        }

        void bindRecent(List<HomeGameBean> list) {
            title.setText("最近玩");
            action.setText("清空");
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(v -> {
                if (mOnClearRecent != null) mOnClearRecent.run();
            });
            adapter.refreshData1(list);
        }

        void bindRecommend(List<HomeGameBean> list) {
            title.setText("热门推荐");
            action.setText("换一批");
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(v -> shuffleRecommendOnce());
            adapter.refreshData1(list);
        }
    }

    /**
     * 游戏网格 item
     */
    class GameVh extends RecyclerView.ViewHolder {
        ImageView cover;
        TextView name;
        TextView vendor;

        public GameVh(@NonNull View itemView) {
            super(itemView);
            cover = itemView.findViewById(R.id.img_cover);
            name = itemView.findViewById(R.id.tv_name);
            vendor = itemView.findViewById(R.id.tv_vendor_tag);
        }

        void bind(HomeGameBean bean, int pos) {
            if (bean == null) return;
            name.setText(bean.getName());
            String v = bean.getCategory();
            if (TextUtils.isEmpty(v)) v = "";
            vendor.setText(v.toUpperCase());
            Glide.with(mContext)
                    .load(bean.getIcon())
                    .placeholder(R.mipmap.game_img_pla1)
                    .error(R.mipmap.game_img_pla1)
                    .dontAnimate()
                    .into(cover);
            itemView.setOnClickListener(view -> {
                if (mGameClick != null) {
                    mGameClick.onItemClick(bean, pos);
                }
            });
        }
    }
}


