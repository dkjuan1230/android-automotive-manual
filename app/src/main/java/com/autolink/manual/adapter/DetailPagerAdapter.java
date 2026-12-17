package com.autolink.manual.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.autolink.manual.fragment.DetailPageFragment;
import com.autolink.manual.model.FunctionCard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DetailPagerAdapter extends FragmentStateAdapter {

    private final List<FunctionCard> functionCards;
    private final Map<Integer, DetailPageFragment> fragmentMap = new HashMap<>();
    private final int gearState;
    private final int safetyMode;

    public DetailPagerAdapter(@NonNull Fragment fragment, List<FunctionCard> functionCards, int gearState, int safetyMode) {
        super(fragment);
        this.functionCards = functionCards;
        this.gearState = gearState;
        this.safetyMode = safetyMode;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        DetailPageFragment f = DetailPageFragment.newInstance(functionCards.get(position), position, gearState, safetyMode);
        fragmentMap.put(position, f);
        return f;
    }

    @Override
    public int getItemCount() {
        return functionCards.size();
    }

    public DetailPageFragment getFragment(int position) {
        return fragmentMap.get(position);
    }
}
