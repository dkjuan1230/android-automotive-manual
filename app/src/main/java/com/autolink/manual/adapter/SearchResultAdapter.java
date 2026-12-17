package com.autolink.manual.adapter;

import android.content.Context;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.multilanguage.R;
import com.autolink.manual.model.SearchResult;

import java.util.ArrayList;
import java.util.List;

public class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.ViewHolder> {
    public static final String TAG = "SearchResultAdapter";
    private List<SearchResult> results;
    private Context context;
    private OnResultClickListener listener;
    private String keyword = "";

    public SearchResultAdapter(List<SearchResult> results, OnResultClickListener listener) {
        this.results = new ArrayList<>(results);
        this.listener = listener;
    }

    public void updateData(List<SearchResult> newResults) {
        Log.d(TAG, "Updating adapter data with size: " + newResults.size());
        this.results.clear();
        this.results.addAll(newResults);
        notifyDataSetChanged();
    }
    
    public void updateData(List<SearchResult> newResults, String keyword) {
        Log.d(TAG, "Updating adapter data with size: " + newResults.size());
        this.results.clear();
        this.results.addAll(newResults);
        this.keyword = keyword != null ? keyword : "";
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_search_result, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SearchResult result = results.get(position);

        // 设置标题（带高亮）
        setHighlightedText(holder.tvTitle, result.getTitle(), keyword);

        // 设置内容描述
//        if (result.getContent() != null && !result.getContent().isEmpty()) {
//            holder.tvContent.setText(result.getContent());
//            holder.tvContent.setVisibility(View.VISIBLE);
//        } else {
//            holder.tvContent.setVisibility(View.GONE);
//        }


        // 设置点击事件
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(result);
            }
        });
    }

    /**
     * 高亮显示文本中的关键词
     */
    private void setHighlightedText(TextView textView, String text, String keyword) {
        if (text == null || keyword == null || keyword.isEmpty()) {
            textView.setText(text);
            return;
        }

        String textLower = text.toLowerCase();
        String keywordLower = keyword.toLowerCase();
        SpannableString spannableString = new SpannableString(text);
        int keywordLength = keyword.length();
        int startIndex = textLower.indexOf(keywordLower);

        // 查找所有匹配的关键词并设置高亮
        while (startIndex != -1) {
            int highlightColor = context.getResources().getColor(R.color.text_blue_color, context.getTheme());
            ForegroundColorSpan span = new ForegroundColorSpan(highlightColor);
            spannableString.setSpan(span, startIndex, startIndex + keywordLength, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            startIndex = textLower.indexOf(keywordLower, startIndex + keywordLength);
        }

        textView.setText(spannableString);
    }

    @Override
    public int getItemCount() {
        return results.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvResultTitle);
        }
    }

    public interface OnResultClickListener {
        void onClick(SearchResult result);
    }
}