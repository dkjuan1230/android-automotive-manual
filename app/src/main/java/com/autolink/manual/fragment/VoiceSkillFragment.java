package com.autolink.manual.fragment;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.multilanguage.R;
import com.autolink.multilanguage.MainActivity;
import com.autolink.manual.adapter.VoiceSkillCategoryAdapter;
import com.autolink.manual.model.ModuleData;
import com.autolink.manual.model.ModuleType;
import com.autolink.manual.model.VoiceSkillCategory;
import com.autolink.manual.repository.DataRepository;

import java.util.ArrayList;
import java.util.List;

import android.content.res.Configuration;
import android.widget.LinearLayout;

public class VoiceSkillFragment extends CommonFragment {
    private static final String ARG_MODULE_DATA = "module_data";

    private RecyclerView rvVoiceSkill;
    private VoiceSkillCategoryAdapter adapter;
    private List<VoiceSkillCategory> categoryList;
    private LinearLayout rootLayout;

    public static VoiceSkillFragment newInstance(ModuleData moduleData) {
        VoiceSkillFragment fragment = new VoiceSkillFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_MODULE_DATA, moduleData);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d("VoiceSkillFragment", "Category list size: " + (categoryList != null ? categoryList.size() : 0));

        ModuleData moduleData = getArguments().getParcelable(ARG_MODULE_DATA);
        if (moduleData != null) {
            categoryList = moduleData.getVoiceSkillCategories();
        } else {
            Log.e("VoiceSkillFragment", "ModuleData passed to fragment is null");
            categoryList = new ArrayList<>();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_voice_skill, container, false);
        rvVoiceSkill = rootView.findViewById(R.id.rvVoiceSkills);
        rootLayout = (LinearLayout) rootView;
        rvVoiceSkill.setLayoutManager(new GridLayoutManager(requireContext(), 3));

        adapter = new VoiceSkillCategoryAdapter(categoryList);
        Log.d("VoiceSkillFragment", "Adapter item count: " + adapter.getItemCount());
        adapter.setOnCategoryClickListener((category, position) -> {
            Log.d("VoiceSkillFragment", "Clicked category: " + category.getCategoryName());

            VoiceSkillDetailFragment detail = VoiceSkillDetailFragment.newInstance(category);

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).showVoiceSkillDetail(detail);
            }
        });

        rvVoiceSkill.setAdapter(adapter);
        Log.d("VoiceSkillFragment", "RecyclerView adapter set");
        return rootView;
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        // 此时 context.getResources() 已经是新语言了
        ModuleData newData = null;
        List<ModuleData> modules = DataRepository.getInstance(requireContext()).getModuleDataList();
        for (ModuleData module : modules) {
            if (module.getModuleType() == ModuleType.VOICE_SKILL) {
                newData = module;
                break;
            }
        }
        if (newData != null && newData.getVoiceSkillCategories() != null) {
            this.categoryList = newData.getVoiceSkillCategories();
            if (adapter != null) {
                adapter.setData(categoryList);
            }
        }

        // 延迟执行，确保主题已完全应用
        if (getView() != null) {
            getView().post(() -> {
                // 1. 更新根布局背景色
                if (rootLayout != null) {
                    rootLayout.setBackgroundColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
                    );
                }

                // 2. 更新 RecyclerView 背景色
                if (rvVoiceSkill != null) {
                    rvVoiceSkill.setBackgroundColor(
                            ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
                    );
                }

                // 3. 更新适配器主题
                if (adapter != null) {
                    adapter.updateTheme();
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (rootLayout != null) {
            rootLayout.setBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.color_voice_main_bg)
            );
        }
    }

    public void navigateByPath(String path) {
        Log.e("VoiceSkillFragment", "navigateByPath = " + path);
    }
    // 在 VoiceSkillFragment 类中添加/修改此方法
    public void refreshData() {
        if (!isAdded() || getContext() == null) return;

        // 1. 重新从 DataRepository 获取最新的多语言数据
        DataRepository repository = DataRepository.getInstance(requireContext());
        List<ModuleData> moduleDataList = repository.getModuleDataList();

        ModuleData newData = null;
        if (moduleDataList != null) {
            for (ModuleData module : moduleDataList) {
                if (module.getModuleType() == ModuleType.VOICE_SKILL) {
                    newData = module;
                    break;
                }
            }
        }

        // 2. 更新成员变量并通知适配器
        if (newData != null && newData.getVoiceSkillCategories() != null) {
            this.categoryList = newData.getVoiceSkillCategories();
            if (adapter != null) {
                // 使用你现有的 setData 方法
                adapter.setData(this.categoryList);
                adapter.notifyDataSetChanged();
            }
        }

        Log.d("VoiceSkillFragment", "🔥 ADB Language Refresh: Voice Skills updated.");
    }
}
