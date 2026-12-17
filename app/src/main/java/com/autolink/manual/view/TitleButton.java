package com.autolink.manual.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.autolink.multilanguage.R;

/**
 * 自定义导航按钮，用于顶部导航栏
 * 支持选中和未选中状态的文本颜色、下划线和文本内容切换
 */
public class TitleButton extends LinearLayout {

    private TextView tvTitle;
    private View line;
    private String titleText;
    private String selectedTitleText;

    public TitleButton(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initView(context, attrs);
    }

    private void initView(Context context, AttributeSet attrs) {
        LayoutInflater.from(context).inflate(R.layout.view_title_button, this, true);
        setOrientation(VERTICAL);

        tvTitle = findViewById(R.id.tvTitle);
        line = findViewById(R.id.line);

        if (attrs != null) {
            TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.TitleButton);
            titleText = ta.getString(R.styleable.TitleButton_titleText);
            selectedTitleText = titleText;
            ta.recycle();
        }
        applyTextColorSelector();
        updateViewState();
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        updateViewState();
    }
    private void updateViewState() {
        boolean selected = isSelected();

        applyFontIfNeeded();
        tvTitle.setSelected(selected);
        tvTitle.setText(
                selected && selectedTitleText != null
                        ? selectedTitleText
                        : titleText
        );
        line.setSelected(selected);
    }

    /**
     * 在主题模式变化时更新颜色
     */
    /**
     * 在主题模式变化时更新（selector 架构）
     */
    public void updateForThemeChange() {
        // 重新用新 theme 构建 ColorStateList
        applyTextColorSelector();

        // 重新触发状态
        updateViewState();
    }
    private void applyTextColorSelector() {
        Context ctx = getContext();

        int unselectColor = ctx.getColor(R.color.text_unselect);
        int selectColor = ctx.getColor(R.color.text_select);

        ColorStateList colorStateList = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_selected},
                        new int[]{}
                },
                new int[]{
                        selectColor,
                        unselectColor
                }
        );

        tvTitle.setTextColor(colorStateList);
    }

    /**
     * GB18030 中文字库自带西里尔字形（字宽偏宽），俄语等非中文语言下会导致字符间距过大。
     * 仅在中文环境下应用该字体，其他语言使用系统默认字体。
     */
    private void applyFontIfNeeded() {
        String lang = getContext().getResources().getConfiguration()
                .getLocales().get(0).getLanguage();
        if ("zh".equals(lang)) {
            Typeface gbFont = Typeface.DEFAULT;
            if (gbFont != null) {
                tvTitle.setTypeface(gbFont);
            }
        } else {
            tvTitle.setTypeface(Typeface.DEFAULT);
        }
    }
    /**
     * 动态设置按钮文字（支持国际化切换）
     * @param resId 字符串资源 ID
     */
    public void setTitleText(int resId) {
        String text = getContext().getString(resId);
        this.titleText = text;
        this.selectedTitleText = text; // 如果你的逻辑中选中和非选中文字一致，则都赋值
        updateViewState();
    }

    /**
     * 动态设置按钮文字（字符串形式）
     */
    public void setTitleText(String text) {
        this.titleText = text;
        this.selectedTitleText = text;
        updateViewState();
    }
}