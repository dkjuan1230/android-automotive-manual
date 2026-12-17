package com.autolink.manual.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.autolink.multilanguage.R;
import com.autolink.manual.adapter.DetailPagerAdapter;
import com.autolink.manual.model.FunctionCard;

import java.util.ArrayList;
import java.util.List;

public class DetailFragment extends Fragment {

    private static final String ARG_FUNCTION_CARDS = "function_cards";
    private static final String ARG_START_POSITION = "start_position";
    private static final String ARG_GEAR_STATE = "gear_state";
    private static final String ARG_SAFETY_MODE = "safety_mode";

    private TextView tvTitle;
    private ImageView backButton;
    private LinearLayout llSelectPoint;
    private ViewPager2 viewPager;

    private List<FunctionCard> functionCards = new ArrayList<>();
    private int currentPosition = 0;
    private int gearState;
    private int safetyMode;

    private LinearLayout rootLayout;

    public static DetailFragment newInstance(
            ArrayList<FunctionCard> functionCards,
            int startPosition,
            int gearState,
            int safetyMode
    ) {
        DetailFragment fragment = new DetailFragment();
        Bundle args = new Bundle();
        args.putParcelableArrayList(ARG_FUNCTION_CARDS, functionCards);
        args.putInt(ARG_START_POSITION, startPosition);
        args.putInt(ARG_GEAR_STATE, gearState);
        args.putInt(ARG_SAFETY_MODE, safetyMode);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            functionCards = getArguments().getParcelableArrayList(ARG_FUNCTION_CARDS);
            currentPosition = getArguments().getInt(ARG_START_POSITION, 0);
            gearState = getArguments().getInt(ARG_GEAR_STATE);
            safetyMode = getArguments().getInt(ARG_SAFETY_MODE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.fragment_detail, container, false);
        rootLayout = (LinearLayout) view;

        initViews(view);
        setupViewPager();

        return view;
    }

    private void initViews(View view) {
        tvTitle = view.findViewById(R.id.tvTitle);
        backButton = view.findViewById(R.id.btnBack);
        llSelectPoint = view.findViewById(R.id.ll_select_point);
        viewPager = view.findViewById(R.id.viewPager);

        backButton.setOnClickListener(v -> requireActivity().onBackPressed());
    }

    private void setupViewPager() {
        DetailPagerAdapter adapter =
                new DetailPagerAdapter(this, functionCards, gearState, safetyMode);

        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(currentPosition, false);

        updateTitle(currentPosition);
        initSelectPoints();

        viewPager.registerOnPageChangeCallback(
                new ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageSelected(int position) {
                        Fragment oldFragment = getChildFragmentManager()
                                .findFragmentByTag("f" + currentPosition);
                        if (oldFragment instanceof DetailPageFragment) {
                            ((DetailPageFragment) oldFragment).setPageVisible(false);
                        }

                        currentPosition = position;
                        updateTitle(position);
                        updateSelectPoints(position);

                        Fragment newFragment = getChildFragmentManager()
                                .findFragmentByTag("f" + position);
                        if (newFragment instanceof DetailPageFragment) {
                            ((DetailPageFragment) newFragment).setPageVisible(true);
                        }
                    }
                });
    }

    private void updateTitle(int position) {
        if (functionCards == null || functionCards.isEmpty()) return;
        tvTitle.setText(functionCards.get(position).getTitle());
    }

    private void initSelectPoints() {
        llSelectPoint.removeAllViews();

        for (int i = 0; i < functionCards.size(); i++) {
            ImageView point = new ImageView(requireContext());
            point.setImageResource(
                    i == currentPosition
                            ? R.drawable.shape_point_select
                            : R.drawable.shape_point_normal
            );

            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
            lp.setMargins(4, 0, 4, 0);
            point.setLayoutParams(lp);

            llSelectPoint.addView(point);
        }
    }

    private void updateSelectPoints(int position) {
        for (int i = 0; i < llSelectPoint.getChildCount(); i++) {
            ImageView iv = (ImageView) llSelectPoint.getChildAt(i);
            iv.setImageResource(
                    i == position
                            ? R.drawable.shape_point_select
                            : R.drawable.shape_point_normal
            );
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        if (getView() != null) {
            getView().post(() -> {
                if (rootLayout != null) {
                    rootLayout.setBackgroundColor(
                            ContextCompat.getColor(
                                    requireContext(),
                                    R.color.color_voice_main_bg
                            )
                    );
                    tvTitle.setTextColor(
                            ContextCompat.getColor(
                                    requireContext(),
                                    R.color.color_voice_skill_category
                            )
                    );
                }
            });
        }
    }

    public List<FunctionCard> getFunctionCards() {
        return functionCards;
    }

    public int getCurrentPosition() {
        return currentPosition;
    }

    public void syncFromFullScreen(int index, int position) {
        if (index < 0 || index >= functionCards.size()) return;

        viewPager.setCurrentItem(index, false);
        currentPosition = index;

        Fragment fragment = getChildFragmentManager()
                .findFragmentByTag("f" + index);

        if (fragment instanceof DetailPageFragment) {
            ((DetailPageFragment) fragment).seekTo(position);
        }
    }

    // 新增
    public ViewPager2 getViewPager() {
        return viewPager;
    }
}
