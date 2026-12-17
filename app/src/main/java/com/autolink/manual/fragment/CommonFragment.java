package com.autolink.manual.fragment;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.multilanguage.R;
import com.autolink.multilanguage.FullScreenVideoActivity;
import com.autolink.manual.adapter.FunctionCardAdapter;
import com.autolink.manual.model.FunctionCard;
import com.autolink.manual.model.ModuleData;

public class CommonFragment extends Fragment {

    private static final String ARG_MODULE_DATA = "module_data";
    private ModuleData moduleData;
    private int currentGearState = 1;
    private int currentSafetyMode = 1;
    private FunctionCardAdapter adapter;

    public static CommonFragment newInstance(ModuleData moduleData) {
        CommonFragment fragment = new CommonFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_MODULE_DATA, moduleData);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            moduleData = getArguments().getParcelable(ARG_MODULE_DATA);
            if (moduleData != null) {
                Log.d("CommonFragment", "Function cards count: " + moduleData.getFunctionCards().size());
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_common, container, false);

        RecyclerView recyclerView = rootView.findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 3));

        // 确保moduleData不为空
        if (moduleData != null) {
            FunctionCardAdapter adapter = new FunctionCardAdapter(moduleData.getFunctionCards(), currentGearState, currentSafetyMode);
            adapter.setOnItemClickListener((card, position, gearState, safetyMode) -> {
                Log.d("CommonFragment", "Card clicked: " + card.getTitle());
                //            gearState = 2;
                if (gearState == 1) {
                    startFullScreenVideo(card,gearState, safetyMode);
                } else {
//                    openDetailFragment(card, gearState, safetyMode);
                }
            });

            recyclerView.setAdapter(adapter);
            this.adapter = adapter;
        }
        return rootView;
    }

//    private void openDetailFragment(FunctionCard card, int gearState, int safetyMode) {
//        // 创建详情页Fragment并传递所有必要参数
//        DetailFragment detailFragment = DetailFragment.newInstance(
//                card,
//                gearState,  // 传递当前档位状态
//                safetyMode,  // 传递当前安全模式
//                0  // 默认播放位置
//        );
//        requireActivity().findViewById(R.id.container).setVisibility(View.VISIBLE);
//        requireActivity().getSupportFragmentManager().beginTransaction()
//                .replace(R.id.container, detailFragment)
//                .addToBackStack("detail")
//                .commit();
//    }

    private void startFullScreenVideo(FunctionCard card, int gearState, int safetyMode) {
        Intent intent = new Intent(requireContext(), FullScreenVideoActivity.class);
        intent.putExtra("videoResId", card.getVideoResId());
        intent.putExtra("gearState", gearState);
        intent.putExtra("safetyMode", safetyMode);
        intent.putExtra("title", card.getTitle()); // 传递标题数据
        intent.putExtra("functionCard", card); // 传递 FunctionCard 对象
        startActivity(intent);
    }

    private void startFullScreenActivity(FunctionCard card, int currentPosition, int gearState, int safetyMode) {
        Intent intent = new Intent(requireContext(), FullScreenVideoActivity.class);
        intent.putExtra("functionCard", card);
        intent.putExtra("currentPosition", currentPosition);
        intent.putExtra("gearState", gearState);
        intent.putExtra("safetyMode", safetyMode);
        startActivity(intent);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d("CommonFragment", "Configuration changed: updating UI for new theme mode");

        // 重新设置背景色，确保在模式切换时正确更新
        if (getView() != null) {
            getView().setBackgroundColor(getResources().getColor(R.color.bg_main_color));
        }

        // 刷新适配器以更新UI，使其响应系统的黑白夜模式变化
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        // 强制RecyclerView重新绘制
        if (getView() != null) {
            RecyclerView recyclerView = getView().findViewById(R.id.recyclerView);
            if (recyclerView != null) {
                recyclerView.invalidate();
                recyclerView.requestLayout();
            }
        }
    }
}