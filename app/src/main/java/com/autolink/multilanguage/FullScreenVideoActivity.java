package com.autolink.multilanguage;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.view.View;
import android.widget.VideoView;

import com.autolink.manual.model.FunctionCard;
import com.autolink.manual.util.ScreenUtil;

import java.util.ArrayList;

public class FullScreenVideoActivity extends BaseActivity implements android.media.MediaPlayer.OnPreparedListener {
    private boolean isVideoPrepared = false;
    private VideoView videoView;
    //    private ImageView fullHalfScreenButton;
//    private TextView tvTitle;
    private RelativeLayout controlsLayout;
    private Runnable hideControlsRunnable;
    private boolean isImmersiveMode = true; // 默认进入沉浸式模式
    private LinearLayout titleBarLayout; // 标题栏布局引用

    public static final int GEAR_P = 1;
    public static final int GEAR_R = 2;
    public static final int GEAR_N = 3;
    public static final int GEAR_D = 4;

    public static final int SAFETY_MODE_OFF = 1;
    public static final int SAFETY_MODE_ON = 2;

    private int gearState = GEAR_P;
    private int safetyMode = SAFETY_MODE_OFF;
    private int currentPosition = 0;
    private FunctionCard functionCard;
    private Handler handler = new Handler(Looper.getMainLooper());

    private ImageView playPauseButton, preButton, rewindButton, fastForwardButton, nextButton;
    private SeekBar seekBar;
    private TextView tvCurrentTime, tvTotalTime;

    private boolean isPlaying = true;
    private int startPosition = 0;
    private ArrayList<FunctionCard> functionCards;
    private int currentIndex = 0;
    // 🔥 接收来自 DetailPageFragment 的播放状态：进入前是否正在播放
    private boolean wasPlayingBeforeEnter = true;


    private Runnable updateSeekBarRunnable = new Runnable() {
        @Override
        public void run() {
            if (videoView != null && isVideoPrepared) {
                int pos = videoView.getCurrentPosition();
                seekBar.setProgress(pos);
                tvCurrentTime.setText(formatTime(pos));
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
//        getWindow().setFlags(
//                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
//                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
//        );
//
//        // 强制在 attach 前透明
//        getWindow().getDecorView().setSystemUiVisibility(
//                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
//                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
//                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
//        );
//
//        // 背景透明
//        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        super.onCreate(savedInstanceState);
        // 移除旧的全屏标志，使用沉浸式模式替代
        setContentView(R.layout.activity_fullscreen_video);
        //设置沉浸式样式
//        ScreenUtil.translucentStatusBar(this.window)
        ScreenUtil.setStatusBarColorByTheme(this, getColor(R.color.transparent));

        // 延迟到获取档位状态后设置沉浸式模式
        videoView = findViewById(R.id.videoView);
        playPauseButton = findViewById(R.id.playPauseButton);
        preButton = findViewById(R.id.preButton);
        rewindButton = findViewById(R.id.rewindButton);
        fastForwardButton = findViewById(R.id.fastForwardButton);
        nextButton = findViewById(R.id.nextButton);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);
//        fullHalfScreenButton = findViewById(R.id.fullHalfScreenButton);
        seekBar = findViewById(R.id.seekBar);
//        tvTitle = findViewById(R.id.tvTitle);
        controlsLayout = findViewById(R.id.controlsLayout);
        titleBarLayout = findViewById(R.id.titleBarLayout); // 获取标题栏布局
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finishWithResult());

        playPauseButton.setImageResource(R.drawable.media_pause_nol_100);

        videoView.setOnPreparedListener(this);
        videoView.setOnCompletionListener(mp -> {
            playPauseButton.setImageResource(R.drawable.media_play_nol_100);
            showControls(); // 播放结束后显示控制栏和标题栏
            handler.removeCallbacks(hideControlsRunnable); // 移除自动隐藏回调
        });
        // 点击屏幕切换沉浸式模式
        videoView.setOnClickListener(v -> toggleImmersiveMode());
        initControlsAutoHide();

        // 获取Intent参数
        if (getIntent() != null) {

            gearState = getIntent().getIntExtra("gearState", GEAR_P);
            safetyMode = getIntent().getIntExtra("safetyMode", SAFETY_MODE_OFF);
            currentPosition = getIntent().getIntExtra("currentPosition", 0);
            functionCards = getIntent().getParcelableArrayListExtra("functionCards");
            currentIndex = getIntent().getIntExtra("startPosition", 0);
            // 🔥 接收 DetailPageFragment 传入的播放状态
            wasPlayingBeforeEnter = getIntent().getBooleanExtra("wasPlaying", true);

            if (functionCards != null && !functionCards.isEmpty()) {
                functionCard = functionCards.get(currentIndex);
            }
            int videoResId = 0;
            String title = "";
            if (functionCard != null) {
                videoResId = functionCard.getVideoResId();
                title = functionCard.getTitle();
            }

            Log.d("FullScreenVideoActivity cff", "onCreate: currentPosition----" + currentPosition);

            if (videoResId != 0) {
                String videoPath = "android.resource://" + getPackageName() + "/" + videoResId;
                Log.d("FullScreenVideoActivity cff", "Video path: " + videoPath);
                videoView.setVideoURI(android.net.Uri.parse(videoPath));
                if (videoView == null) {
                    Log.e("FullScreenVideoActivity cff", "VideoView is null!");
                }
            }

//            if (title != null) {
//                tvTitle.setText(title);
//            }

            // 根据档位状态设置沉浸式模式
            updateImmersiveMode();
        }

        // 播放/暂停按钮
        playPauseButton.setOnClickListener(v -> {
            if (videoView.isPlaying()) {
                videoView.pause();
                playPauseButton.setImageResource(R.drawable.media_play_nol_100);
            } else {
                videoView.start();
                playPauseButton.setImageResource(R.drawable.media_pause_nol_100);
            }
        });
        rewindButton.setOnClickListener(v -> {
            int pos = seekBar.getProgress() - 11_000;
            if (pos < 0) pos = 0;
            videoView.seekTo(pos);
            seekBar.setProgress(pos);
        });

        fastForwardButton.setOnClickListener(v -> {
            int pos = seekBar.getProgress() + 11_000;
            int duration = videoView.getDuration();
            if (pos > duration) pos = duration;
            videoView.seekTo(pos);
            seekBar.setProgress(pos);
        });

        nextButton.setOnClickListener(v -> {
            if (currentIndex < functionCards.size() - 1) {
                playVideoAtIndex(currentIndex + 1, 0);
            }
        });

        preButton.setOnClickListener(v -> {
            if (currentIndex > 0) {
                playVideoAtIndex(currentIndex - 1, 0);
            }
        });

        // 全屏/半屏按钮
//        fullHalfScreenButton.setOnClickListener(v -> {
//            if (videoView.isPlaying()) {
//                currentPosition = videoView.getCurrentPosition();
//                videoView.pause();
//            }
//            Intent intent = new Intent(FullScreenVideoActivity.this, MainActivity.class);
//            intent.putExtra("functionCard", functionCard);
//            intent.putExtra("currentPosition", currentPosition);
//            intent.putExtra("gearState", gearState);
//            intent.putExtra("safetyMode", safetyMode);
//            intent.putExtra("showDetail", true);
//            startActivity(intent);
//            finish();
//        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            Log.e("FullScreenVideoActivity cff", "Video error: what = " + what + ", extra = " + extra);
            return true;
        });
        // SeekBar事件
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    videoView.seekTo(progress);
                    tvCurrentTime.setText(formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // 停止更新进度条
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (isVideoPrepared) {
                    videoView.seekTo(seekBar.getProgress());
                }
                if (!videoView.isPlaying()) {
                    videoView.start();
                    playPauseButton.setImageResource(R.drawable.media_pause_nol_100);
                }
            }
        });
    }

//    private void openDetailFragment(FunctionCard card, int gearState, int safetyMode, int currentPosition) {
//        // 创建详情页Fragment并传递所有必要参数
//        Fragment detailFragment = DetailFragment.newInstance(
//                card,
//                gearState,  // 传递当前档位状态
//                safetyMode,  // 传递当前安全模式
//                currentPosition  // 传递当前播放位置
//        );
//        // 使用FragmentTransaction替换当前Activity中的Fragment容器
//        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
//        transaction.replace(android.R.id.content, detailFragment);
//        transaction.addToBackStack(null);
//        transaction.commit();
//    }

    @Override
    public void onPrepared(android.media.MediaPlayer mp) {
        isVideoPrepared = true;

        // 新增：确保从Intent拿到的currentPosition生效
        if (currentPosition > 0) {
            videoView.seekTo(currentPosition);
        }

        // 🔥 尊重来自 DetailPageFragment 的播放状态：进入前如果是暂停的，这里也不播放
        if (wasPlayingBeforeEnter) {
            videoView.start();
            playPauseButton.setImageResource(R.drawable.media_pause_nol_100);
        } else {
            playPauseButton.setImageResource(R.drawable.media_play_nol_100);
        }

        seekBar.setMax(videoView.getDuration());
        tvTotalTime.setText(formatTime(videoView.getDuration()));
        tvCurrentTime.setText(formatTime(currentPosition));

        handler.post(updateSeekBarRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoView != null) {
            currentPosition = videoView.getCurrentPosition();
        }
    }

    private void initControlsAutoHide() {
        hideControlsRunnable = new Runnable() {
            @Override
            public void run() {
                if (isImmersiveMode) {
                    controlsLayout.setVisibility(View.GONE);
                    titleBarLayout.setVisibility(View.GONE);
                    updateSystemUiVisibility(true);
                }
            }
        };
        showControls();
    }

    // 切换沉浸式模式
    private void toggleImmersiveMode() {
        isImmersiveMode = !isImmersiveMode;
        if (isImmersiveMode) {
            // 进入沉浸式模式
            controlsLayout.setVisibility(View.GONE);
            titleBarLayout.setVisibility(View.GONE);
            updateSystemUiVisibility(true);
            handler.postDelayed(hideControlsRunnable, 3000);
        } else {
            // 退出沉浸式模式
            controlsLayout.setVisibility(View.VISIBLE);
            titleBarLayout.setVisibility(View.VISIBLE);
            updateSystemUiVisibility(false);
            showControls(); // 显示控制栏并重置计时器
        }
    }

    // 更新系统UI可见性
    private void updateSystemUiVisibility(boolean immersive) {
        if (immersive) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
        }
    }

    private void showControls() {
        controlsLayout.setVisibility(View.VISIBLE);
        titleBarLayout.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideControlsRunnable);
        handler.postDelayed(hideControlsRunnable, 3000); // 3秒后自动隐藏
    }

    private void updateImmersiveMode() {
        if (gearState == GEAR_P) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
            updateSystemUiVisibility(isImmersiveMode);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateImmersiveMode();
    }
    private String formatTime(int millis) {
        int totalSeconds = millis / 1000;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
    private void finishWithResult() {
        Intent data = new Intent();
        data.putExtra("result_index", currentIndex);
        data.putExtra("result_position", videoView.getCurrentPosition());
        data.putExtra("result_was_playing", videoView.isPlaying()); // 🔥 传回当前播放状态
        setResult(RESULT_OK, data);
        finish();
    }
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finishWithResult();
    }

    private void playVideoAtIndex(int index, int startPosition) {
        if (functionCards == null || functionCards.isEmpty()) return;
        if (index < 0 || index >= functionCards.size()) return;

        currentIndex = index;
        functionCard = functionCards.get(currentIndex);
        currentPosition = startPosition;

        int videoResId = functionCard.getVideoResId();
        if (videoResId == 0) return;

        String videoPath = "android.resource://" + getPackageName() + "/" + videoResId;
        videoView.setVideoURI(Uri.parse(videoPath));

        // 在 setOnPrepared 回调里自动 seekTo(currentPosition)
        // 保证切换视频后进度条、播放位置与 DetailFragment 同步
    }

}