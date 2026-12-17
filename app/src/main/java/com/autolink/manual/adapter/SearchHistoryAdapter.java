package com.autolink.manual.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.manual.utils.FontUtils;
import com.autolink.multilanguage.R;

import java.util.ArrayList;
import java.util.List;

public class SearchHistoryAdapter extends RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder> {
    private List<String> historyItems;
    private OnHistoryClickListener listener;
    private boolean isEditMode = false;
    private Context context; // 上下文引用
    private int titleContainerWidth = 0; // 标题容器宽度

    public void setEditMode(boolean editMode) {
        isEditMode = editMode;
        notifyDataSetChanged();
    }
    public boolean isEditMode() {
        return isEditMode;
    }

    public SearchHistoryAdapter(List<String> historyItems, OnHistoryClickListener listener) {
        this.historyItems = new ArrayList<>(historyItems);
        this.listener = listener;
    }
    
    // 设置标题容器宽度，用于第一行item的margin
    public void setTitleContainerWidth(int width) {
        this.titleContainerWidth = width;
        notifyDataSetChanged();
    }
    
    // 提供带有Context参数的构造函数
    public SearchHistoryAdapter(List<String> historyItems, OnHistoryClickListener listener, Context context) {
        this.historyItems = new ArrayList<>(historyItems);
        this.listener = listener;
        this.context = context;
        // 默认设置一个合理的初始值，确保第一行不会紧贴边缘
        this.titleContainerWidth = dpToPx(context, 40);
    }
    
    // dp转px工具方法
    private int dpToPx(Context context, float dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density + 0.5f);
    }



    public void updateData(List<String> newHistoryItems) {
        this.historyItems.clear();
        this.historyItems.addAll(newHistoryItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (position < historyItems.size()) {
            String keyword = historyItems.get(position);
            FontUtils.applyCnFont(holder.tvKeyword);
            holder.tvKeyword.setText(keyword);
            
            // 控制删除按钮显示
            holder.ivDelete.setVisibility(isEditMode ? View.VISIBLE : View.GONE);

            holder.itemView.setOnClickListener(v -> {
                if (!isEditMode && listener != null) {
                    listener.onClick(keyword);
                }
            });
            
            // 长按进入编辑模式
//            holder.itemView.setOnLongClickListener(v -> {
//                isEditMode = true;
//                notifyDataSetChanged();
//                return true;
//            });
            
            // 删除按钮点击事件
            holder.ivDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(position);
                }
            });
            
//            // 设置item边距，第一行第一个item需要特殊处理，让它看起来像是在标题后面
//            if (position == 0 && titleContainerWidth > 0) {
//                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
//                if (params != null) {
//                    // 第一个item的左边距设置为标题容器宽度加上一点间距
//                    params.leftMargin = titleContainerWidth + (context != null ? dpToPx(context, 10) : 10);
//                    holder.itemView.setLayoutParams(params);
//                }
//            } else {
//                // 确保其他item使用默认左边距
//                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
//                if (params != null) {
//                    params.leftMargin = context != null ? dpToPx(context, 10) : 10;
//                    holder.itemView.setLayoutParams(params);
//                }
//            }
        }
    }

    @Override
    public int getItemCount() {
        return historyItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvKeyword;
        ImageView ivDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvKeyword = itemView.findViewById(R.id.tv_history);
            ivDelete = itemView.findViewById(R.id.iv_item_delete);
        }
    }

    public interface OnHistoryClickListener {
        void onClick(String keyword);
        void onDeleteClick(int position);
    }
}