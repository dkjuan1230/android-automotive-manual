package com.autolink.manual.fragment;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.manual.model.ModuleType;
import com.autolink.manual.repository.DataRepository;
import com.autolink.multilanguage.R;
import com.autolink.multilanguage.FullScreenVideoActivity;
import com.autolink.multilanguage.MainActivity;
import com.autolink.multilanguage.UserManualWebViewActivity;
import com.autolink.manual.adapter.FunctionCardAdapter;
import com.autolink.manual.adapter.MiddleAdapter;
import com.autolink.manual.adapter.TopAdapter;
import com.autolink.manual.model.FunctionCard;
import com.autolink.manual.model.ModuleData;
import com.autolink.manual.utils.GridSpaceItemDecoration;
import com.autolink.manual.utils.LinearSpaceItemDecoration;

import java.util.ArrayList;
import java.util.List;

public class HighLightFragment extends Fragment {

    private static final String ARG_MODULE_DATA = "module_data";
    private ModuleData moduleData;
    private int currentGearState = 1;
    private int currentSafetyMode = 1;
    private FunctionCardAdapter adapter;
    private LinearLayout rootLayout; // 添加根布局引用
    private TextView tvOwner;
    private TextView tvHighlight;

    public static HighLightFragment newInstance(ModuleData moduleData) {
        HighLightFragment fragment = new HighLightFragment();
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
        View rootView = inflater.inflate(R.layout.fragment_highlight, container, false);
        rootLayout = (LinearLayout) rootView;
        tvOwner = rootView.findViewById(R.id.tv_owner);
        tvHighlight = rootView.findViewById(R.id.tv_highlight);
        RecyclerView recyclerView_top = rootView.findViewById(R.id.recyclerView_top);
        recyclerView_top.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerView_top.addItemDecoration(new LinearSpaceItemDecoration(20));
        //UI 默认都是44
        RecyclerView recyclerView_middle = rootView.findViewById(R.id.recyclerView_middle);
        recyclerView_middle.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerView_middle.addItemDecoration(new LinearSpaceItemDecoration(22));

        RecyclerView recyclerView = rootView.findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        recyclerView.addItemDecoration(new GridSpaceItemDecoration(3, 22, 20));

        // 确保moduleData不为空
        if (moduleData != null) {
            TopAdapter topAdapter = new TopAdapter(moduleData.getTopBnner(), currentGearState, currentSafetyMode);
            topAdapter.setOnItemClickListener((card, position, gearState, safetyMode) -> {
                Log.d("N80KS", "Card clicked: " + card.getTitle());
                //            gearState = 2;
                if (card.getTextTitle() != null) {//card.getTitle()     card.getTitle()
                    String h5Path = card.getDescription();
                    if (h5Path != null && !h5Path.isEmpty()) {
                        Intent intent = UserManualWebViewActivity.newIntent(getContext(), h5Path, card.getTextTitle());
                        startActivity(intent);
                        Log.d("N80KS", "Starting UserManualWebViewActivity with path: " + h5Path);
                    } else {
                        Log.e("N80KS", "Invalid H5 path for user manual: " + h5Path);
                    }
                }
            });
            recyclerView_top.setAdapter(topAdapter);
            recyclerView_top.setNestedScrollingEnabled(false);

            MiddleAdapter middleAdapter = new MiddleAdapter(moduleData.getMustSee(), currentGearState, currentSafetyMode);
            middleAdapter.setOnItemClickListener((card, position, gearState, safetyMode) -> {
                Log.d("N80KS", "Card clicked: " + card.getTitle());
                //            gearState = 2;
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity())
                            .onMiddleCardClicked(card);
                }
            });
            recyclerView_middle.setAdapter(middleAdapter);
            recyclerView_middle.setNestedScrollingEnabled(false);

            FunctionCardAdapter adapter = new FunctionCardAdapter(moduleData.getFunctionCards(), currentGearState, currentSafetyMode);
            adapter.setOnItemClickListener((card, position, gearState, safetyMode) -> {
                Log.d("N80KS", "Card clicked: " + card.getTitle());
                //            gearState = 2;
                if (gearState != 1) {
                    startFullScreenVideo(card,gearState, safetyMode);
                } else {
                    openDetailFragment(card, gearState, safetyMode);
                }
            });
            recyclerView.setAdapter(adapter);
            recyclerView.setNestedScrollingEnabled(false);
            this.adapter = adapter;
        }
        return rootView;
    }

    private void openDetailFragment(FunctionCard card, int gearState, int safetyMode) {
        int startPos = moduleData.getFunctionCards().indexOf(card);

        DetailFragment detailFragment = DetailFragment.newInstance(
                new ArrayList<>(moduleData.getFunctionCards()),
                startPos,
                gearState,
                safetyMode
        );

        ((MainActivity) requireActivity()).showDetailFragment(detailFragment);
    }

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

        // 延迟执行，确保主题已完全应用
        if (getView() != null) {
            getView().post(() -> {
                // 1. 更新根布局背景色
                if (rootLayout != null) {
                    rootLayout.setBackgroundColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
                    );
                    // 更新 TextView 背景色
                    tvOwner.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_skill_category)
                    );
                    tvHighlight.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_skill_category)
                    );
                }

//                // 2. 更新RecyclerView背景色
//                if (rvVoiceSkill != null) {
//                    rvVoiceSkill.setBackgroundColor(
//                            ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
//                    );
//                }
//
//                // 3. 更新适配器主题
//                if (adapter != null) {
//                    adapter.updateTheme();
//                }
            });
        }
    }

    public void navigateByPath(String path) {
        Log.e("UserManualFragment", "navigateByPath = " + path);

        // 例如：
        // userguide::驾驶操作

//        navigateBySearchTitle(path.split("::")[1]);
    }

    /**
     * 根据华为 deepLink 的 fNum 参数导航到对应页面
     * @param fNum 功能编号，如 SF-10044789_f6507
     * @param type 跳转来源类型（可选）
     */
    public void navigateByFNum(String fNum, String type) {
        Log.d(TAG, "navigateByFNum called: fNum=" + fNum + ", type=" + type);
        if (fNum == null || fNum.isEmpty()) return;

        if (fNum.startsWith("SF-10044789_")) {
            String subCode = fNum.substring("SF-10044789_".length());
            Log.d(TAG, "Sub code extracted: " + subCode);

            // 根据 subCode 判断具体类型
            if ("f6507".equals(subCode)) {
                // 亮点功能首页
                Log.d(TAG, "Navigate to highlight function home");
                // 滚动到顶部
                RecyclerView recyclerView = getView().findViewById(R.id.recyclerView);
                if (recyclerView != null) {
                    recyclerView.scrollToPosition(0);
                }
            } else if ("f6508".equals(subCode)) {
                // 语音技能
                Log.d(TAG, "Navigate to voice skill");
            } else if ("f6509".equals(subCode)) {
                // 用户手册
                Log.d(TAG, "Navigate to user manual from highlight");
            }
        }
    }

    private static final String TAG = "HighLightFragment";

    // 在 HighLightFragment 类中添加此方法
    public void refreshData() {
        if (!isAdded() || getContext() == null) return;

        // 重新获取数据源
        DataRepository repository = DataRepository.getInstance(requireContext());
        List<ModuleData> moduleDataList = repository.getModuleDataList();

        ModuleData newData = null;
        if (moduleDataList != null) {
            for (ModuleData data : moduleDataList) {
                if (data.getModuleType() == ModuleType.HIGHLIGHT) {
                    newData = data;
                    break;
                }
            }
        }

        // 更新当前的 moduleData
        if (newData != null) {
            this.moduleData = newData;
            
            // 获取当前视图中的 RecyclerView 组件
            View view = getView();
            if (view != null) {
                RecyclerView recyclerView_top = view.findViewById(R.id.recyclerView_top);
                RecyclerView recyclerView_middle = view.findViewById(R.id.recyclerView_middle);
                RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

                if (recyclerView_top != null) {
                    TopAdapter currentTopAdapter = (TopAdapter) recyclerView_top.getAdapter();
                    if (currentTopAdapter != null) {
                        // 更新适配器数据
                        currentTopAdapter.updateData(newData.getTopBnner());
                        currentTopAdapter.notifyDataSetChanged();
                    }
                }

                if (recyclerView_middle != null) {
                    MiddleAdapter currentMiddleAdapter = (MiddleAdapter) recyclerView_middle.getAdapter();
                    if (currentMiddleAdapter != null) {
                        // 更新适配器数据
                        currentMiddleAdapter.updateData(newData.getMustSee());
                        currentMiddleAdapter.notifyDataSetChanged();
                    }
                }

                if (recyclerView != null) {
                    FunctionCardAdapter currentAdapter = (FunctionCardAdapter) recyclerView.getAdapter();
                    if (currentAdapter != null) {
                        // 更新适配器数据
                        currentAdapter.updateData(newData.getFunctionCards());
                        currentAdapter.notifyDataSetChanged();
                        
                        // 更新成员变量引用
                        this.adapter = currentAdapter;
                    }
                }
            }
        }

        Log.d("HighLightFragment", "🔥 ADB Language Refresh: Highlights updated.");
    }
}