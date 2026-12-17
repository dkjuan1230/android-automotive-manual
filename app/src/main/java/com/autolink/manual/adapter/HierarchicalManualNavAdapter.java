package com.autolink.manual.adapter;

import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.multilanguage.R;
import com.autolink.manual.model.HierarchicalManualSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HierarchicalManualNavAdapter extends RecyclerView.Adapter<HierarchicalManualNavAdapter.NavViewHolder> {

    private List<HierarchicalManualSection> originalSections;
    private List<HierarchicalManualSection> flattenedSections;
    private final OnSectionClickListener listener;
    private int selectedPosition = -1;
    private HierarchicalManualSection selectedSection = null;

    public HierarchicalManualNavAdapter(List<HierarchicalManualSection> sections, OnSectionClickListener listener) {
        this.originalSections = sections;
        this.listener = listener;
        this.flattenedSections = new ArrayList<>();
        // 扁平化层级结构
        flattenSections(sections, 0);
    }

    // 增加此方法
// 修改后
    public void setNewData(List<HierarchicalManualSection> newSections) {
        this.originalSections = newSections;

        // 必须重置这两个字段！因为旧的对象引用在新语言列表里已经不存在了
        this.selectedSection = null;
        this.selectedPosition = -1;

        this.flattenedSections.clear();
        if (newSections != null) {
            flattenSections(newSections, 0);
        }
        notifyDataSetChanged();
    }
    /**
     * 在当前扁平化列表中，查找某个 Section 的位置
     */
    public int getPosition(HierarchicalManualSection target) {
        if (target == null) return -1;

        for (int i = 0; i < flattenedSections.size(); i++) {
            if (flattenedSections.get(i) == target) {
                return i;
            }
        }
        return -1;
    }
    /**
     * 展开到指定 section（展开所有父节点）
     */
    public void expandToSection(HierarchicalManualSection target) {
        if (target == null) return;

        HierarchicalManualSection parent = target.getParent();
        boolean changed = false;

        while (parent != null) {
            if (!parent.isExpanded()) {
                parent.setExpanded(true);
                changed = true;
            }
            parent = parent.getParent();
        }

        if (changed) {
            refreshFlattenedSections();
        }
    }
    /**
     * 模拟点击某个 section（触发和用户点击一致的行为）
     */
    public void simulateClick(HierarchicalManualSection target) {
        int position = getPosition(target);
        if (position == -1) return;

        HierarchicalManualSection section = flattenedSections.get(position);

        if (section.hasChildren()) {
            // 容器节点：展开
            section.setExpanded(true);
            refreshFlattenedSections();
        } else {
            // 叶子节点：选中 + 回调
            if (position != selectedPosition) {
                if (listener != null) {
                    listener.onSectionClick(section, position);
                }
            }
        }
    }

    // 将层级结构扁平化为列表
    private void flattenSections(List<HierarchicalManualSection> sections, int depth) {
        if (sections == null || sections.isEmpty()) {
            return;
        }
        for (HierarchicalManualSection section : sections) {
            // 设置显示缩进深度
            section.setDisplayLevel(depth);
            flattenedSections.add(section);

            // 如果是展开状态，递归添加子章节
            if (section.isExpanded() && section.hasChildren()) {
                flattenSections(section.getChildren(), depth + 1);
            }
        }
    }

    // 刷新扁平化列表
    public void refreshFlattenedSections() {
        flattenedSections.clear();
        if (originalSections != null && !originalSections.isEmpty()) {
            flattenSections(originalSections, 0);
        }
        notifyDataSetChanged();
    }

    public void setSelectedSection(HierarchicalManualSection section) {
        if (section == selectedSection) return;

        HierarchicalManualSection previous = selectedSection;
        selectedSection = section;
        
        // 🔥 关键修复：同时更新 selectedPosition
        selectedPosition = (section != null) ? findPositionBySection(section) : -1;

        // 刷新旧选中项
        if (previous != null) {
            int prevPos = findPositionBySection(previous);
            if (prevPos != -1) notifyItemChanged(prevPos);
        }

        // 刷新新选中项
        if (selectedSection != null) {
            int newPos = findPositionBySection(selectedSection);
            if (newPos != -1) notifyItemChanged(newPos);
        }
    }
    /**
     * 在当前扁平化列表中，根据标题查找位置
     */
    public int findPositionByTitle(String title) {
        if (title == null || title.isEmpty()) return -1;

        for (int i = 0; i < flattenedSections.size(); i++) {
            HierarchicalManualSection section = flattenedSections.get(i);
            if (title.equals(section.getTitle())) {
                return i;
            }
        }
        return -1;
    }
    /**
     * 获取指定位置的章节
     */
    public HierarchicalManualSection getItem(int position) {
        if (position < 0 || position >= flattenedSections.size()) {
            return null;
        }
        return flattenedSections.get(position);
    }

    /**
     * 根据父章节标题和子章节标题查找章节位置
     * 用于从外部跳转到特定的层级结构中的章节
     *
     * @param parentTitle 父章节标题，如"智慧出行"
     * @param childTitle 子章节标题，如"能量中心"
     * @return 找到的章节在扁平化列表中的位置，未找到返回-1
     */
    public int findSectionPositionByTitle(String parentTitle, String childTitle) {
        Log.d("HierarchicalManualNavAdapter", "Finding section position for parent: " + parentTitle + ", child: " + childTitle);

        // 首先查找父章节并展开它
        boolean foundParent = false;
        for (int i = 0; i < flattenedSections.size(); i++) {
            HierarchicalManualSection section = flattenedSections.get(i);
            if (section.getTitle().equals(parentTitle) && section.hasChildren()) {
                // 确保父章节是展开的
                if (!section.isExpanded()) {
                    section.setExpanded(true);
                    refreshFlattenedSections();
                    // 重新查找，因为列表结构已经改变
                    return findSectionPositionByTitle(parentTitle, childTitle);
                }
                foundParent = true;
                break;
            }
        }

        if (!foundParent) {
            // 如果没有找到父章节，尝试直接查找子章节
            for (int i = 0; i < flattenedSections.size(); i++) {
                if (flattenedSections.get(i).getTitle().equals(childTitle)) {
                    return i;
                }
            }
            Log.w("HierarchicalManualNavAdapter", "Could not find parent section: " + parentTitle);
        } else {
            // 查找子章节
            for (int i = 0; i < flattenedSections.size(); i++) {
                if (flattenedSections.get(i).getTitle().equals(childTitle)) {
                    return i;
                }
            }
        }

        // 如果仍然没有找到，尝试通过递归遍历原始层级结构查找
        int position = findSectionPositionInTree(originalSections, parentTitle, childTitle, 0);
        if (position != -1) {
            return position;
        }

        Log.w("HierarchicalManualNavAdapter", "Could not find section with parent: " + parentTitle + " and child: " + childTitle);
        return -1;
    }

    /**
     * 递归遍历层级结构查找章节位置
     */
    private int findSectionPositionInTree(List<HierarchicalManualSection> sections, String parentTitle, String childTitle, int startPosition) {
        for (HierarchicalManualSection section : sections) {
            if (section.getTitle().equals(parentTitle) && section.hasChildren()) {
                // 确保父章节展开
                if (!section.isExpanded()) {
                    section.setExpanded(true);
                    refreshFlattenedSections();
                    // 重新查找
                    return findSectionPositionByTitle(parentTitle, childTitle);
                }
                // 查找子章节
                for (HierarchicalManualSection child : section.getChildren()) {
                    if (child.getTitle().equals(childTitle)) {
                        // 在扁平化列表中查找这个子章节的位置
                        for (int i = 0; i < flattenedSections.size(); i++) {
                            if (flattenedSections.get(i) == child) {
                                return i;
                            }
                        }
                    }
                }
            } else if (section.hasChildren()) {
                // 递归查找子章节
                int result = findSectionPositionInTree(section.getChildren(), parentTitle, childTitle, startPosition + 1);
                if (result != -1) {
                    return result;
                }
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public NavViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manual_nav_hierarchical, parent, false);
        return new NavViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NavViewHolder holder, int position) {
        HierarchicalManualSection section = flattenedSections.get(position);
        holder.titleView.setText(section.getTitle());

        // 设置选中状态
        boolean isSelected = section == selectedSection;
        holder.itemView.setSelected(isSelected);

        // 设置文字颜色
        if (isSelected) {
            // 选中状态使用蓝色，不加粗
            holder.titleView.setTextColor(holder.itemView.getResources().getColor(R.color.text_blue_color));
            holder.titleView.setTypeface(null, android.graphics.Typeface.NORMAL);
        } else {
            holder.titleView.setTextColor(holder.itemView.getResources().getColor(R.color.text_main_black));
            holder.titleView.setTypeface(null, android.graphics.Typeface.NORMAL);
        }

        if (section.getLevel() == 1) {
            holder.titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, 32);
//            holder.iv_logo.setImageResource(R.drawable.ic_list_item);
//            holder.iv_logo.setVisibility(View.VISIBLE);
        } else {
            holder.titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, 32);
//            holder.iv_logo.setVisibility(View.INVISIBLE);
        }

        // 保持标题左对齐，不设置额外缩进
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.titleView.getLayoutParams();
        params.leftMargin = 30*(section.getLevel() - 1);
        holder.titleView.requestLayout();

        // 阿拉伯语时文字靠右对齐，其他语言靠左，避免中英文混合导致标题靠左
        String lang = Locale.getDefault().getLanguage().substring(0, 2).toLowerCase();
        if ("ar".equals(lang)) {
            holder.titleView.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        } else {
            holder.titleView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        }

        // 显示或隐藏展开/折叠图标
        if (section.hasChildren()) {
            holder.expandIcon.setVisibility(View.VISIBLE);
            // ✅ 修复复用问题：每次都明确设置 rotation
            holder.expandIcon.setRotation(section.isExpanded() ? 90f : 0f);
        } else {
            holder.expandIcon.setVisibility(View.INVISIBLE);
            holder.expandIcon.setRotation(0f); // 安全起见
        }

        // 点击事件 点击整行时的处理
        holder.itemView.setOnClickListener(v -> {
            if (section.hasChildren()) {
                // 如果有子节点，点击整行也能展开/折叠
                toggleSection(section, position);
            } else {
                if (listener != null) {
                    if (section != selectedSection) {
                        setSelectedSection(section);
                        if (listener != null) {
                            listener.onSectionClick(section, position);
                        }
                    }
                }
            }
        });

        // 点击展开/折叠图标 - 单独处理图标点击
        holder.expandIcon.setOnClickListener(v -> {
            toggleSection(section, position);
        });
    }

    // 统一处理展开/折叠逻辑
    private void toggleSection(HierarchicalManualSection section, int position) {
        boolean expand = !section.isExpanded();
        section.setExpanded(expand);

        if (expand) {
            // 当一级节点被展开时，重置它的直接子节点为折叠
            if (section.getLevel() == 1 && section.hasChildren()) {
                for (HierarchicalManualSection child : section.getChildren()) {
                    child.setExpanded(false);
                }
            }
        }

        notifyItemChanged(position);
        refreshFlattenedSectionsWithoutResetSelected();
    }

    // 新增一个刷新扁平化列表，但保持 selectedSection 的方法
    public void refreshFlattenedSectionsWithoutResetSelected() {
        // 🔥 关键修复：保存选中的 Section 对象，而不是位置
        // 因为折叠后子节点不在扁平化列表中，位置会失效，但 Section 对象还在
        HierarchicalManualSection currentSelectedSection = selectedSection;
        
        flattenedSections.clear();
        if (originalSections != null && !originalSections.isEmpty()) {
            flattenSections(originalSections, 0);
        }
        notifyDataSetChanged();
        
        // 🔥 重新查找选中 Section 在新列表中的位置
        if (currentSelectedSection != null) {
            int newPos = findPositionBySection(currentSelectedSection);
            if (newPos != -1) {
                selectedPosition = newPos;
                selectedSection = currentSelectedSection;
                Log.d("HierarchicalManualNavAdapter", "Restored selected section: " + currentSelectedSection.getTitle() + " at position " + newPos);
            } else {
                // 如果选中的 Section 不在当前扁平化列表中（比如父节点被折叠了）
                // 保持 selectedSection 对象，但位置设为 -1
                selectedSection = currentSelectedSection;
                selectedPosition = -1;
                Log.d("HierarchicalManualNavAdapter", "Selected section not in flattened list (parent collapsed): " + currentSelectedSection.getTitle());
            }
        }
    }

    @Override
    public int getItemCount() {
        return flattenedSections.size();
    }

    public interface OnSectionClickListener {
        void onSectionClick(HierarchicalManualSection section, int position);
    }

    static class NavViewHolder extends RecyclerView.ViewHolder {
        //        ImageView iv_logo;
        TextView titleView;
        ImageView expandIcon;

        public NavViewHolder(@NonNull View itemView) {
            super(itemView);
//            iv_logo = itemView.findViewById(R.id.iv_logo);
            titleView = itemView.findViewById(R.id.tvManualSection);
            expandIcon = itemView.findViewById(R.id.ivExpandIcon);
        }
    }

    public int findPositionBySection(HierarchicalManualSection target) {
        if (target == null) return -1;

        for (int i = 0; i < flattenedSections.size(); i++) {
            if (flattenedSections.get(i) == target) {
                return i;
            }
        }
        return -1;
    }
}