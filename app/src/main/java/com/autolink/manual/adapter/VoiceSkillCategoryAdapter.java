package com.autolink.manual.adapter;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.multilanguage.R;
import com.autolink.manual.model.VoiceSkillCategory;

import java.util.ArrayList;
import java.util.List;

public class VoiceSkillCategoryAdapter extends RecyclerView.Adapter<VoiceSkillCategoryAdapter.CategoryViewHolder> {

    private List<VoiceSkillCategory> categoryList;
    private OnCategoryClickListener listener;

    public VoiceSkillCategoryAdapter(List<VoiceSkillCategory> categoryList) {
        this.categoryList = categoryList != null ? categoryList : new ArrayList<>();
    }

    public void setData(List<VoiceSkillCategory> newList) {
        if (newList == null) {
            categoryList = new ArrayList<>();
        } else {
            categoryList = newList;
        }
        notifyDataSetChanged();
    }

    public void setOnCategoryClickListener(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_voice_skill_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        VoiceSkillCategory category = categoryList.get(position);
        holder.iv_background.setImageResource(R.drawable.bg_white_radio20);
        holder.iconIv.setImageResource(category.getIconResId());
        holder.nameTv.setText(category.getCategoryName());
        // 设置文本颜色，使其跟随主题变化
        holder.nameTv.setTextColor(holder.itemView.getResources().getColor(R.color.color_voice_skill_category));
        holder.commandsTv.setTextColor(holder.itemView.getResources().getColor(R.color.color_voice_skill_commands));

        // 显示前3条指令（适配UI）
        StringBuilder cmdText = new StringBuilder();
        if (!category.getGroups().isEmpty()) {
            List<String> firstGroupCmds = category.getGroups().get(0).getCommands();
            for (int i = 0; i < Math.min(3, firstGroupCmds.size()); i++) {
                cmdText.append("“").append(firstGroupCmds.get(i)).append("”\n");
            }
        }
        holder.commandsTv.setText(cmdText.toString().trim());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(category, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        int count = categoryList.size();
        Log.d("VoiceSkillCategoryAdapter", "Item count: " + count);
        return count;
    }

    public interface OnCategoryClickListener {
        void onCategoryClick(VoiceSkillCategory category, int position);
    }

    /**
     * 更新所有可见项的图标和文本颜色以适应主题变化
     */
    public void updateTheme() {
        notifyDataSetChanged();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        ImageView iv_background;
        ImageView iconIv;
        TextView nameTv;
        TextView commandsTv;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            iv_background = itemView.findViewById(R.id.iv_background);
            iconIv = itemView.findViewById(R.id.iv_category_icon);
            nameTv = itemView.findViewById(R.id.tv_category_name);
            commandsTv = itemView.findViewById(R.id.tv_commands);
        }
    }
}