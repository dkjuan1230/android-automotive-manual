package com.autolink.manual.fragment;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.autolink.multilanguage.R;
import com.autolink.multilanguage.FullScreenVideoActivity;
import com.autolink.manual.model.FunctionCard;

import java.util.ArrayList;

public class DetailPageFragment extends Fragment {

    private static final String ARG_CARD = "functionCard";
    private static final String ARG_PAGE_INDEX = "page_index";

    private VideoView videoView;
    private ImageView playPauseButton, fullScreenButton;
    private SeekBar seekBar;
    private TextView tvDetailTitle, tvDetailDesc, tvCurrentTime, tvTotalTime;

    private FunctionCard functionCard;
    private int pageIndex;

    private boolean isCompleted = false;
    private boolean isPausedByUser = false;
    private boolean isPageVisible = false;
    private boolean videoPrepared = false;
    private int pendingSeekPosition = -1;
    private boolean isFragmentReady = false;

    private Handler handler = new Handler(Looper.getMainLooper());

    public static DetailPageFragment newInstance(FunctionCard functionCard, int pageIndex, int gearState, int safetyMode) {
        DetailPageFragment fragment = new DetailPageFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_CARD, functionCard);
        args.putInt(ARG_PAGE_INDEX, pageIndex);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_detail_page, container, false);

        videoView = view.findViewById(R.id.videoView);
        playPauseButton = view.findViewById(R.id.playPauseButton);
        fullScreenButton = view.findViewById(R.id.fullScreenButton);
        seekBar = view.findViewById(R.id.seekBar);
        tvDetailTitle = view.findViewById(R.id.tvDetailTitle);
        tvDetailDesc = view.findViewById(R.id.tvDetailDesc);
        tvCurrentTime = view.findViewById(R.id.tvCurrentTime);
        tvTotalTime = view.findViewById(R.id.tvTotalTime);

        if (getArguments() != null) {
            functionCard = getArguments().getParcelable(ARG_CARD);
            pageIndex = getArguments().getInt(ARG_PAGE_INDEX);
        }

        setupVideo();
        setupListeners();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        isFragmentReady = true;

        // 新增：首次进入时自动播放视频（排除用户手动暂停的情况）
        if (videoPrepared && !videoView.isPlaying() && !isCompleted && !isPausedByUser) {
            videoView.start();
            playPauseButton.setImageResource(R.drawable.media_pause_nol_56);
        }

        // 保留 pendingSeekPosition 的处理
        if (pendingSeekPosition >= 0) {
            seekTo(pendingSeekPosition);
            pendingSeekPosition = -1;
        }


        // 尝试自动播放
        tryStartVideo();
    }

    private void setupVideo() {
        if (functionCard == null) return;

        int videoResId = functionCard.getVideoResId();
        if (videoResId == 0) {
            Toast.makeText(requireContext(), "无法加载视频资源", Toast.LENGTH_SHORT).show();
            return;
        }

        String videoPath = "android.resource://" + requireContext().getPackageName() + "/" + videoResId;
        videoView.setVideoURI(Uri.parse(videoPath));

        tvDetailTitle.setText(functionCard.getTitle());
        tvDetailDesc.setText(functionCard.getDescription());

        videoView.setOnPreparedListener(mp -> {
            videoPrepared = true;
            int duration = mp.getDuration();
            seekBar.setMax(duration);
            tvTotalTime.setText(formatTime(duration));

            if (pendingSeekPosition >= 0) {
                videoView.seekTo(pendingSeekPosition);
                pendingSeekPosition = -1;
            }

            tryStartVideo();
            startProgressTimer();
        });

        videoView.setOnCompletionListener(mp -> {
            isCompleted = true;
            playPauseButton.setImageResource(R.drawable.media_play_nol_56);
        });
    }

    private void setupListeners() {
        playPauseButton.setOnClickListener(v -> {
            if (videoView.isPlaying()) {
                videoView.pause();
                isPausedByUser = true;
                playPauseButton.setImageResource(R.drawable.media_play_nol_56);
            } else {
                videoView.start();
                isPausedByUser = false;
                isCompleted = false;
                playPauseButton.setImageResource(R.drawable.media_pause_nol_56);
            }
        });

        fullScreenButton.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), FullScreenVideoActivity.class);
            intent.putParcelableArrayListExtra(
                    "functionCards",
                    new ArrayList<>(((DetailFragment) requireParentFragment()).getFunctionCards())
            );
            intent.putExtra("startPosition", pageIndex);
            intent.putExtra("currentPosition", videoView.getCurrentPosition());
            // 🔥 传入当前播放状态，让全屏页知道进入前是暂停还是播放中
            intent.putExtra("wasPlaying", videoView.isPlaying());
            startActivityForResult(intent, 1001);
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) videoView.seekTo(progress);
                tvCurrentTime.setText(formatTime(videoView.getCurrentPosition()));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    private void startProgressTimer() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (videoView != null) {
                    seekBar.setProgress(videoView.getCurrentPosition());
                    tvCurrentTime.setText(formatTime(videoView.getCurrentPosition()));
                    handler.postDelayed(this, 200);
                }
            }
        });
    }

    private void tryStartVideo() {
        if (!videoPrepared || !isFragmentReady || isCompleted || isPausedByUser) return; // 增加 isPausedByUser 判断

        if (!videoView.isPlaying()) {
            videoView.start();
            playPauseButton.setImageResource(R.drawable.media_pause_nol_56);
        }
    }

    private String formatTime(int millis) {
        int sec = millis / 1000;
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    public void setPageVisible(boolean visible) {
        isPageVisible = visible;

        if (!videoPrepared || !isFragmentReady) return;

        if (visible) {
            // 左右滑动回来：自动播放（不检查 isPausedByUser）
            if (!videoView.isPlaying() && !isCompleted) {
                videoView.start();
                playPauseButton.setImageResource(R.drawable.media_pause_nol_56);
            }
        } else {
            if (videoView.isPlaying()) {
                videoView.pause();
                playPauseButton.setImageResource(R.drawable.media_play_nol_56);
            }
        }
    }

    public void seekTo(int position) {
        if (!videoPrepared || !isFragmentReady) {
            pendingSeekPosition = position;
            return;
        }

        videoView.seekTo(position);
        seekBar.setProgress(position);
        tvCurrentTime.setText(formatTime(position));

        if (isPausedByUser) {
            // 全屏返回：用户之前暂停过 → seek 到正确位置后立即暂停
            // 使用 post 确保在 setPageVisible(true) 的 start() 完全生效后执行
            videoView.post(() -> {
                if (videoView != null && videoView.isPlaying()) {
                    videoView.pause();
                    playPauseButton.setImageResource(R.drawable.media_play_nol_56);
                }
            });
        } else {
            tryStartVideo();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (videoView != null) videoView.stopPlayback();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null) {
            int index = data.getIntExtra("result_index", 0);
            int pos = data.getIntExtra("result_position", 0);
            // 🔥 获取全屏页返回的实际播放状态
            boolean wasPlayingInFullScreen = data.getBooleanExtra("result_was_playing", true);

            DetailFragment parent = (DetailFragment) requireParentFragment();
            if (parent != null) {
                parent.getViewPager().setCurrentItem(index, false);

                Fragment fragment = parent.getChildFragmentManager().findFragmentByTag("f" + index);
                if (fragment instanceof DetailPageFragment) {
                    DetailPageFragment dpf = (DetailPageFragment) fragment;
                    // 🔥 用全屏页的实际播放状态更新 isPausedByUser，而不是依赖进入前的状态
                    dpf.isPausedByUser = !wasPlayingInFullScreen;
                    dpf.seekTo(pos);
                }
            }
        }
    }
}
