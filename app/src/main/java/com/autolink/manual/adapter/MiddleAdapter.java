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
import com.autolink.manual.model.FunctionCard;

import java.util.List;

//亮点功能中间适配器
public class MiddleAdapter extends RecyclerView.Adapter<MiddleAdapter.CardViewHolder> {

    private static final String TAG = "FunctionCardAdapter";
    private final List<FunctionCard> cardList;
    private OnItemClickListener listener;
    private int currentGearState;
    private int currentSafetyMode;

    public MiddleAdapter(List<FunctionCard> cardList, int currentGearState, int currentSafetyMode) {
        this.cardList = cardList;
        this.currentGearState = currentGearState;
        this.currentSafetyMode = currentSafetyMode;
        Log.d(TAG, "Constructor: Created adapter  " + cardList.size() + " function cards");
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card_middle, parent, false);
        Log.d(TAG, "onCreateViewHolder: Created new view holder");
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        FunctionCard card = cardList.get(position);
        holder.imageView.setImageResource(card.getImageResId());
        holder.titleView.setText(card.getTextTitle());

        holder.itemView.setOnClickListener(v -> {
            Log.d(TAG, "FunctionCard clicked: position = " + position + ", title = " + card.getTitle());

            if (listener != null) {
                listener.onItemClick(card, position, currentGearState, currentSafetyMode);
            }
        });
    }

    @Override
    public int getItemCount() {
        Log.d(TAG, "getItemCount: item count: " + cardList.size());
        return cardList.size();
    }

    public interface OnItemClickListener {
        void onItemClick(FunctionCard card, int position, int currentGearState, int currentSafetyMode);
    }

    // 更新数据的方法
    public void updateData(List<FunctionCard> newCardList) {
        this.cardList.clear();
        this.cardList.addAll(newCardList);
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView titleView;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.iv_card_image);
            titleView = itemView.findViewById(R.id.tv_card_title);
        }
    }
}