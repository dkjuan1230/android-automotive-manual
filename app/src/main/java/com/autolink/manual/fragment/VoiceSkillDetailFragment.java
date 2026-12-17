package com.autolink.manual.fragment;

import android.annotation.SuppressLint;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.autolink.multilanguage.R;
import com.autolink.manual.model.VoiceSkillCategory;
import com.google.android.flexbox.AlignItems;
import com.google.android.flexbox.FlexDirection;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.flexbox.JustifyContent;

import java.util.List;


public class VoiceSkillDetailFragment extends CommonFragment {

    private static final String ARG_CATEGORY = "category";
    private VoiceSkillCategory category;
    private LinearLayout rootLayout; // 添加根布局引用

    ImageView backIv,iconIv;
    TextView nameTv,descTv,tv_label;

    public static VoiceSkillDetailFragment newInstance(VoiceSkillCategory category) {
        VoiceSkillDetailFragment fragment = new VoiceSkillDetailFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            category = getArguments().getParcelable(ARG_CATEGORY);
        }
    }

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_voice_skill_detail, container, false);

        // 获取根布局
        rootLayout = (LinearLayout) rootView;
        // 绑定控件
        backIv = rootView.findViewById(R.id.iv_back);
        iconIv = rootView.findViewById(R.id.iv_detail_icon);
        tv_label = rootView.findViewById(R.id.tv_label);
        nameTv = rootView.findViewById(R.id.tv_detail_name);
        descTv = rootView.findViewById(R.id.tv_detail_desc);

        LinearLayout commandGroupsLayout = rootView.findViewById(R.id.ll_command_groups);
        commandGroupsLayout.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        if (category != null) {
            // 详情页图片
            iconIv.setImageResource(category.getDetailIconResId());
            nameTv.setText(category.getCategoryName());
            descTv.setText(category.getDescription());

            List<VoiceSkillCategory.VoiceSkillGroup> groups = category.getGroups();
            if (groups != null) {
                for (VoiceSkillCategory.VoiceSkillGroup group : groups) {
                    List<String> commands = group.getCommands();
                    if (commands != null && !commands.isEmpty()) {

                        // 添加分组标题
                        TextView groupTitle = new TextView(requireContext());
                        groupTitle.setText(group.getGroupName());
                        groupTitle.setTextSize(32);
                        groupTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_voice_skill_category));
                        groupTitle.setPadding(0, 56, 0, 36);
                        // 强制 LTR：位置固定在左侧，阿拉伯语文本仍在视图内按 RTL 正常渲染
                        groupTitle.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        groupTitle.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
                        groupTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
                        groupTitle.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                        commandGroupsLayout.addView(groupTitle);



                        // 创建指令容器
                        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                                1312,LinearLayout.LayoutParams.WRAP_CONTENT
                        );
                        FlexboxLayout commandRow = new FlexboxLayout(requireContext());
                        commandRow.setLayoutParams(layoutParams);
                        // 强制 LTR：指令条目固定从左侧排列，避免阿拉伯语下整体镜像
                        commandRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        commandRow.setFlexDirection(FlexDirection.ROW);
                        commandRow.setJustifyContent(JustifyContent.FLEX_START);
                        commandRow.setAlignItems(AlignItems.CENTER);
                        commandRow.setFlexWrap(com.google.android.flexbox.FlexWrap.WRAP);  // 允许换行
                        commandRow.setBackgroundResource(R.drawable.bg_white_radio20);
                        commandRow.setPadding(40, 32, 40, 0);
                        commandRow.setClipToPadding(false);
                        commandRow.setClipChildren(false);
//                        commandRow.setPadding(40, 32, 40, 32);



                        // 3. 指令布局参数（控制间距）
                        FlexboxLayout.LayoutParams cmdParams = new FlexboxLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );
//                        FlexboxLayout.LayoutParams cmdParams = new FlexboxLayout.LayoutParams(
//                                384,  // 384/2=192dp（根据你的设计调整）
//                                40
//                        );
                        cmdParams.setMarginEnd(48); // 指令之间的间距

                        // 4. 添加指令
                        for (String command : commands) {
                            TextView cmdTv = new TextView(requireContext());
                            cmdTv.setText("\"" + command + "\"");
                            cmdTv.setTextSize(32);
                            cmdTv.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_voice_skill_commands));
                            cmdTv.setGravity(Gravity.START | Gravity.CENTER_VERTICAL); // 左对齐 + 垂直居中
                            cmdTv.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // 强制 LTR：指令条目固定从左侧排列，避免阿拉伯语下整体镜像
                            cmdTv.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG); // 阿拉伯语文本按内容方向渲染
                            cmdTv.setPadding(0, 0, 0, 32); // 文字左侧与引号间距
                            cmdTv.setLayoutParams(cmdParams);
//                            cmdTv.setMinWidth(384);
                            cmdTv.setMinWidth(360);
                            cmdTv.setHeight(75);
                            commandRow.addView(cmdTv);
                        }


                        // 5. 添加到总布局
                        commandGroupsLayout.addView(commandRow);
                    }
                }
            }
        }

        // 返回事件
        backIv.setOnClickListener(v -> {
            requireActivity().onBackPressed();
        });

        return rootView;
    }

    // dp 转 px 工具方法
    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
    
    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig); // 调用父类实现，确保基础主题适配

        // 延迟执行，确保主题已完全应用
        if (getView() != null) {
            getView().post(() -> {
                // 1. 更新根布局背景色
                if (rootLayout != null) {
                    rootLayout.setBackgroundColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
                    );
                }

                backIv.setImageResource(R.drawable.ic_back);
                nameTv.setTextColor(getContext().getColor(R.color.color_voice_skill_category));
                descTv.setTextColor(getContext().getColor(R.color.color_voice_skill_commands));
                tv_label.setTextColor(getContext().getColor(R.color.color_voice_skill_category));

                updateColors();
            });
        }
    }
    
    /**
     * 更新Fragment中所有视图的颜色，适配当前主题模式
     */
    private void updateColors() {
        if (getView() == null || requireContext() == null) return;
        
        int bgColor = ContextCompat.getColor(requireContext(), R.color.bg_main_color);
        int titleColor = ContextCompat.getColor(requireContext(), R.color.text_main_black);
        int contentColor = ContextCompat.getColor(requireContext(), R.color.text_main_black);
        
        // 更新静态视图的颜色
        TextView nameTv = getView().findViewById(R.id.tv_detail_name);
        TextView descTv = getView().findViewById(R.id.tv_detail_desc);
        if (nameTv != null) {
            nameTv.setTextColor(titleColor);
        }
        if (descTv != null) {
            descTv.setTextColor(contentColor);
        }
        
        // 更新动态创建的视图颜色
        LinearLayout commandGroupsLayout = getView().findViewById(R.id.ll_command_groups);
        if (commandGroupsLayout != null) {
            updateChildViewsColor(commandGroupsLayout, titleColor, contentColor, bgColor);
        }
        
        // 由于commandRow是动态创建的，我们需要确保它的背景色在创建时也使用主题相关颜色
        // 这部分在视图创建时已经处理，这里主要是确保在主题切换时更新
    }
    
    /**
     * 递归更新所有子视图的颜色
     */
    private void updateChildViewsColor(ViewGroup viewGroup, int titleColor, int contentColor, int bgColor) {
        int childCount = viewGroup.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = viewGroup.getChildAt(i);
            
            // 更新FlexboxLayout的背景色
            if (child instanceof FlexboxLayout) {
//                child.setBackgroundResource(R.drawable.bg_white_radio20);
                Drawable bg = child.getBackground().mutate();

                if (bg instanceof StateListDrawable) {
                    StateListDrawable sld = (StateListDrawable) bg;

                    // 取 selector 里的当前 drawable（最常用方法，取当前状态）
                    Drawable current = sld.getCurrent();

                    if (current instanceof GradientDrawable) {
                        ((GradientDrawable) current).setColor(
                                ContextCompat.getColor(requireContext(), R.color.white_black)
                        );
                    }
                } else if (bg instanceof GradientDrawable) {
                    ((GradientDrawable) bg).setColor(
                            ContextCompat.getColor(requireContext(), R.color.white_black)
                    );
                }
            }
            
            // 更新TextView的颜色
            if (child instanceof TextView) {
                TextView textView = (TextView) child;
                // 根据文本大小判断类型，应用不同颜色
                if (textView.getTextSize() >= 30) {
                    // 分组标题
                    textView.setTextColor(titleColor);
                } else if (textView.getTextSize() >= 26) {
                    // 命令文本
                    textView.setTextColor(contentColor);
                }
            } else if (child instanceof ViewGroup) {
                // 递归处理子视图
                updateChildViewsColor((ViewGroup) child, titleColor, contentColor, bgColor);
            }
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // 在页面可见时确保颜色正确显示
        updateColors();
    }
}