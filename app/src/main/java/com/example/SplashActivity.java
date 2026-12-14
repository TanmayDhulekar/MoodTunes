package com.example;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.data.MoodRepository;
import com.example.ui.AvatarAdapter;
import com.example.util.HapticUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 3-Stage cyber-obsidian Splash & Onboarding activity:
 * Stage 1: Polygonal cyan note reveal & halo pulse
 * Stage 2: Welcome to MOODTUNES — Your Mood, your Tunes
 * Stage 3: First-time listener profile setup (username + 6 avatar picker)
 */
public class SplashActivity extends AppCompatActivity {

    private FrameLayout rootSplash;
    private View stage1Container;
    private FrameLayout containerStage1Logo;
    private ImageView imgStage1Note;
    private ImageView ivStage1Moodtunes;

    private LinearLayout stage2Container;
    private TextView tvStage2Welcome;
    private ImageView ivStage2Moodtunes;
    private TextView tvStage2Tagline;

    private ScrollView stage3Container;
    private ImageView ivSplashSelectedAvatar;
    private RecyclerView rvSplashAvatars;
    private EditText etSplashUsername;
    private TextView tvSplashError;
    private Button btnSplashContinue;
    private AvatarAdapter avatarAdapter;

    private MoodRepository moodRepository;
    private int selectedAvatarRes = R.drawable.avatar_1;
    private final List<Integer> avatarDrawables = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int currentStage = 1;
    private boolean isTransitioning = false;
    private ObjectAnimator breathingAnimator;

    private final Runnable transitionToStage2Runnable = this::animateToStage2;
    private final Runnable transitionFromStage2Runnable = this::handleStage2Completion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSplashScreen().setOnExitAnimationListener(splashScreenView -> splashScreenView.remove());
        }
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        moodRepository = MoodRepository.getInstance(this);

        initAvatarList();
        bindViews();
        setupInteractionListeners();
        setupStage3Setup();
        startStage1Animation();
    }

    private void initAvatarList() {
        avatarDrawables.add(R.drawable.avatar_1);
        avatarDrawables.add(R.drawable.avatar_2);
        avatarDrawables.add(R.drawable.avatar_3);
        avatarDrawables.add(R.drawable.avatar_4);
        avatarDrawables.add(R.drawable.avatar_5);
        avatarDrawables.add(R.drawable.avatar_6);
    }

    private void bindViews() {
        rootSplash = findViewById(R.id.root_splash);
        stage1Container = findViewById(R.id.stage1_container);
        containerStage1Logo = findViewById(R.id.container_stage1_logo);
        imgStage1Note = findViewById(R.id.img_stage1_note);
        ivStage1Moodtunes = findViewById(R.id.iv_stage1_moodtunes);

        stage2Container = findViewById(R.id.stage2_container);
        tvStage2Welcome = findViewById(R.id.tv_stage2_welcome);
        ivStage2Moodtunes = findViewById(R.id.iv_stage2_moodtunes);
        tvStage2Tagline = findViewById(R.id.tv_stage2_tagline);

        stage3Container = findViewById(R.id.stage3_container);
        ivSplashSelectedAvatar = findViewById(R.id.iv_splash_selected_avatar);
        rvSplashAvatars = findViewById(R.id.rv_splash_avatars);
        etSplashUsername = findViewById(R.id.et_splash_username);
        tvSplashError = findViewById(R.id.tv_splash_error);
        btnSplashContinue = findViewById(R.id.btn_splash_continue);
    }

    private void setupInteractionListeners() {
        rootSplash.setOnClickListener(v -> {
            if (isTransitioning) return;
            if (currentStage == 1) {
                handler.removeCallbacks(transitionToStage2Runnable);
                animateToStage2();
            } else if (currentStage == 2) {
                handler.removeCallbacks(transitionFromStage2Runnable);
                handleStage2Completion();
            }
        });
    }

    private void startStage1Animation() {
        currentStage = 1;

        containerStage1Logo.setScaleX(0.80f);
        containerStage1Logo.setScaleY(0.80f);
        containerStage1Logo.setAlpha(0.0f);

        PropertyValuesHolder pvhScaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.80f, 1.0f);
        PropertyValuesHolder pvhScaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.80f, 1.0f);
        PropertyValuesHolder pvhAlpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.0f, 1.0f);

        ObjectAnimator noteSpringAnim = ObjectAnimator.ofPropertyValuesHolder(
                containerStage1Logo, pvhScaleX, pvhScaleY, pvhAlpha);
        noteSpringAnim.setDuration(900);
        noteSpringAnim.setInterpolator(new OvershootInterpolator(1.25f));
        noteSpringAnim.start();

        ivStage1Moodtunes.setAlpha(0.0f);
        ivStage1Moodtunes.setTranslationY(dpToPx(32));
        ivStage1Moodtunes.animate()
                .alpha(1.0f)
                .translationY(0.0f)
                .setDuration(750)
                .setStartDelay(300)
                .setInterpolator(new PathInterpolator(0.25f, 1.0f, 0.5f, 1.0f))
                .start();

        breathingAnimator = ObjectAnimator.ofPropertyValuesHolder(
                imgStage1Note,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.045f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.045f)
        );
        breathingAnimator.setDuration(1200);
        breathingAnimator.setRepeatMode(ObjectAnimator.REVERSE);
        breathingAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        breathingAnimator.setInterpolator(new DecelerateInterpolator());
        breathingAnimator.setStartDelay(900);
        breathingAnimator.start();

        handler.postDelayed(transitionToStage2Runnable, 2100);
    }

    private void animateToStage2() {
        if (isFinishing() || isDestroyed()) return;
        currentStage = 2;
        isTransitioning = true;

        if (breathingAnimator != null) {
            breathingAnimator.cancel();
        }
        HapticUtil.performClick(rootSplash);

        stage1Container.animate()
                .alpha(0.0f)
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        stage1Container.setVisibility(View.GONE);
                        isTransitioning = false;
                    }
                })
                .start();

        stage2Container.setVisibility(View.VISIBLE);
        stage2Container.setAlpha(0.0f);
        stage2Container.animate().alpha(1.0f).setDuration(500).start();

        tvStage2Welcome.setTranslationY(dpToPx(24));
        tvStage2Welcome.setAlpha(0.0f);
        tvStage2Welcome.animate()
                .translationY(0.0f)
                .alpha(1.0f)
                .setDuration(480)
                .setInterpolator(new PathInterpolator(0.25f, 1.0f, 0.5f, 1.0f))
                .start();

        ivStage2Moodtunes.setTranslationY(dpToPx(32));
        ivStage2Moodtunes.setScaleX(0.90f);
        ivStage2Moodtunes.setScaleY(0.90f);
        ivStage2Moodtunes.setAlpha(0.0f);
        ivStage2Moodtunes.animate()
                .translationY(0.0f)
                .scaleX(1.0f)
                .scaleY(1.0f)
                .alpha(1.0f)
                .setStartDelay(90)
                .setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.15f))
                .start();

        tvStage2Tagline.setTranslationY(dpToPx(20));
        tvStage2Tagline.setAlpha(0.0f);
        tvStage2Tagline.animate()
                .translationY(0.0f)
                .alpha(1.0f)
                .setStartDelay(180)
                .setDuration(480)
                .setInterpolator(new PathInterpolator(0.25f, 1.0f, 0.5f, 1.0f))
                .start();

        handler.postDelayed(transitionFromStage2Runnable, 2200);
    }

    private void handleStage2Completion() {
        if (isFinishing() || isDestroyed()) return;
        handler.removeCallbacks(transitionFromStage2Runnable);

        if (!moodRepository.isProfileCreated() && stage3Container != null) {
            animateToStage3Setup();
        } else {
            launchMainActivity();
        }
    }

    private void animateToStage3Setup() {
        currentStage = 3;
        isTransitioning = true;
        HapticUtil.performClick(rootSplash);

        stage2Container.animate()
                .alpha(0.0f)
                .translationY(-dpToPx(36))
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        stage2Container.setVisibility(View.GONE);
                        isTransitioning = false;
                    }
                })
                .start();

        stage3Container.setVisibility(View.VISIBLE);
        stage3Container.setAlpha(0.0f);
        stage3Container.setTranslationY(dpToPx(70));
        stage3Container.animate()
                .alpha(1.0f)
                .translationY(0.0f)
                .setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.05f))
                .start();
    }

    private void setupStage3Setup() {
        if (rvSplashAvatars == null) return;

        rvSplashAvatars.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        avatarAdapter = new AvatarAdapter(avatarDrawables, selectedAvatarRes, (resId, position) -> {
            selectedAvatarRes = resId;
            ivSplashSelectedAvatar.setImageResource(resId);
            HapticUtil.performClick(rvSplashAvatars);
        });
        rvSplashAvatars.setAdapter(avatarAdapter);

        if (btnSplashContinue != null) {
            btnSplashContinue.setOnClickListener(v -> {
                String username = etSplashUsername.getText() != null
                        ? etSplashUsername.getText().toString().trim()
                        : "";
                if (TextUtils.isEmpty(username)) {
                    tvSplashError.setText("Please enter a username to continue");
                    tvSplashError.setVisibility(View.VISIBLE);
                    HapticUtil.performClick(v);
                    return;
                }

                tvSplashError.setVisibility(View.GONE);
                int chosenAvatar = avatarAdapter.getSelectedAvatarResId();
                moodRepository.createOrUpdateProfile(username, chosenAvatar);
                HapticUtil.performSuccessTick(this);
                Toast.makeText(this, "Welcome to MoodTunes, " + username + "!", Toast.LENGTH_SHORT).show();
                launchMainActivity();
            });
        }
    }

    private void launchMainActivity() {
        if (isFinishing() || isDestroyed()) return;
        handler.removeCallbacks(transitionFromStage2Runnable);
        handler.removeCallbacks(transitionToStage2Runnable);

        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (breathingAnimator != null) {
            breathingAnimator.cancel();
        }
    }
}
