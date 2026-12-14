package com.example;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.UserProfile;
import com.example.util.HapticUtil;

/**
 * Profile & Studio Settings screen backed by MoodRepository and Room SongRepository.
 */
public class ProfileActivity extends AppCompatActivity {

    private MoodRepository moodRepository;
    private SongRepository songRepository;
    private UserProfile user;

    private ImageView imgProfileAvatar;
    private TextView tvProfileName, tvProfileSoundId, tvProfileStatus;
    private TextView tvProfileLocalCount, tvProfileWishlistCount, tvProfileScansCount;
    private EditText etProfileUsername;
    private Button btnSaveProfileName, btnProfileLogout, btnEditProfileDialog;
    private SwitchCompat switchProfileHaptics, switchProfileAutoPlay;

    private FrameLayout[] avatarSlots;
    private final int[] avatarDrawables = new int[]{
            R.drawable.avatar_1,
            R.drawable.avatar_2,
            R.drawable.avatar_3,
            R.drawable.avatar_4,
            R.drawable.avatar_5,
            R.drawable.avatar_6
    };
    private int selectedAvatarRes = R.drawable.avatar_1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        moodRepository = MoodRepository.getInstance(this);
        songRepository = new SongRepository(this);
        user = moodRepository.getUserProfile();
        selectedAvatarRes = user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.avatar_1;

        bindViews();
        setupAvatarSlots();
        setupListeners();
        populateData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        user = moodRepository.getUserProfile();
        populateData();
    }

    private void bindViews() {
        View btnBack = findViewById(R.id.btn_profile_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                finish();
            });
        }

        imgProfileAvatar = findViewById(R.id.img_profile_avatar);
        tvProfileName = findViewById(R.id.tv_profile_name);
        tvProfileSoundId = findViewById(R.id.tv_profile_sound_id);
        tvProfileStatus = findViewById(R.id.tv_profile_status);
        tvProfileLocalCount = findViewById(R.id.tv_profile_local_count);
        tvProfileWishlistCount = findViewById(R.id.tv_profile_wishlist_count);
        tvProfileScansCount = findViewById(R.id.tv_profile_scans_count);
        etProfileUsername = findViewById(R.id.et_profile_username);
        btnSaveProfileName = findViewById(R.id.btn_save_profile_name);
        btnProfileLogout = findViewById(R.id.btn_profile_logout);
        btnEditProfileDialog = findViewById(R.id.btn_edit_profile_dialog);
        switchProfileHaptics = findViewById(R.id.switch_profile_haptics);
        switchProfileAutoPlay = findViewById(R.id.switch_profile_autoplay);

        avatarSlots = new FrameLayout[]{
                findViewById(R.id.slot_avatar_1),
                findViewById(R.id.slot_avatar_2),
                findViewById(R.id.slot_avatar_3),
                findViewById(R.id.slot_avatar_4),
                findViewById(R.id.slot_avatar_5),
                findViewById(R.id.slot_avatar_6)
        };
    }

    private void setupAvatarSlots() {
        for (int i = 0; i < avatarSlots.length; i++) {
            final int resId = avatarDrawables[i];
            if (avatarSlots[i] == null) continue;
            avatarSlots[i].setOnClickListener(v -> {
                HapticUtil.performClick(v);
                selectedAvatarRes = resId;
                moodRepository.createOrUpdateProfile(user.getName(), resId);
                user = moodRepository.getUserProfile();
                imgProfileAvatar.setImageResource(resId);
                highlightSelectedAvatarSlot();
                Toast.makeText(this, "Avatar updated", Toast.LENGTH_SHORT).show();
            });
        }
        highlightSelectedAvatarSlot();
    }

    private void highlightSelectedAvatarSlot() {
        for (int i = 0; i < avatarSlots.length; i++) {
            if (avatarSlots[i] == null) continue;
            avatarSlots[i].setBackgroundResource(
                    avatarDrawables[i] == selectedAvatarRes
                            ? R.drawable.bg_avatar_selected
                            : R.drawable.bg_avatar_unselected
            );
        }
    }

    private void setupListeners() {
        btnSaveProfileName.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            String newName = etProfileUsername.getText() != null
                    ? etProfileUsername.getText().toString().trim()
                    : "";
            if (!newName.isEmpty()) {
                moodRepository.createOrUpdateProfile(newName, selectedAvatarRes);
                user = moodRepository.getUserProfile();
                populateData();
                Toast.makeText(this, "Username updated to " + newName, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please enter a valid username", Toast.LENGTH_SHORT).show();
            }
        });

        switchProfileHaptics.setOnCheckedChangeListener((buttonView, isChecked) -> {
            user.setHapticFeedbackEnabled(isChecked);
            moodRepository.saveProfilePreferences();
            if (isChecked) {
                HapticUtil.performClick(buttonView);
            }
        });

        switchProfileAutoPlay.setOnCheckedChangeListener((buttonView, isChecked) -> {
            user.setAutoPlayOnDetection(isChecked);
            moodRepository.saveProfilePreferences();
            HapticUtil.performClick(buttonView);
        });

        btnEditProfileDialog.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            showEditProfileDialog();
        });

        btnProfileLogout.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            moodRepository.resetProfileSession();
            Intent intent = new Intent(this, SplashActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void showEditProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_profile, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        EditText etName = view.findViewById(R.id.et_edit_profile_username);
        GridLayout gridAvatars = view.findViewById(R.id.grid_edit_avatar_slots);
        Button btnSave = view.findViewById(R.id.btn_save_edit_profile);

        etName.setText(user.getName());
        final int[] tempAvatar = new int[]{selectedAvatarRes};
        final FrameLayout[] tempSlots = new FrameLayout[avatarDrawables.length];

        float dp = getResources().getDisplayMetrics().density;
        int sizePx = (int) (64 * dp);
        int marginPx = (int) (8 * dp);

        for (int i = 0; i < avatarDrawables.length; i++) {
            final int resId = avatarDrawables[i];
            FrameLayout slot = new FrameLayout(this);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = sizePx;
            params.height = sizePx;
            params.setMargins(marginPx, marginPx, marginPx, marginPx);
            slot.setLayoutParams(params);
            slot.setPadding((int) (4 * dp), (int) (4 * dp), (int) (4 * dp), (int) (4 * dp));
            slot.setBackgroundResource(resId == tempAvatar[0] ? R.drawable.bg_avatar_selected : R.drawable.bg_avatar_unselected);

            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            iv.setImageResource(resId);
            slot.addView(iv);

            slot.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                tempAvatar[0] = resId;
                for (int j = 0; j < tempSlots.length; j++) {
                    if (tempSlots[j] != null) {
                        tempSlots[j].setBackgroundResource(
                                avatarDrawables[j] == tempAvatar[0]
                                        ? R.drawable.bg_avatar_selected
                                        : R.drawable.bg_avatar_unselected
                        );
                    }
                }
            });

            tempSlots[i] = slot;
            gridAvatars.addView(slot);
        }

        btnSave.setOnClickListener(v -> {
            String newName = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (!newName.isEmpty()) {
                selectedAvatarRes = tempAvatar[0];
                moodRepository.createOrUpdateProfile(newName, selectedAvatarRes);
                user = moodRepository.getUserProfile();
                populateData();
                highlightSelectedAvatarSlot();
                HapticUtil.performSuccessTick(this);
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void populateData() {
        tvProfileName.setText(user.getName());
        tvProfileSoundId.setText("Sound ID: " + user.getSoundId() + " • FER+ Studio");
        tvProfileStatus.setText("Room Local Library Active");
        imgProfileAvatar.setImageResource(user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.avatar_1);
        tvProfileScansCount.setText(String.valueOf(user.getTotalScansCount()));
        etProfileUsername.setText(user.getName());

        switchProfileHaptics.setChecked(user.isHapticFeedbackEnabled());
        switchProfileAutoPlay.setChecked(user.isAutoPlayOnDetection());

        songRepository.getStats(stats -> {
            if (isFinishing() || isDestroyed()) return;
            tvProfileLocalCount.setText(String.valueOf(stats[0]));
            tvProfileWishlistCount.setText(String.valueOf(stats[1]));
        });
    }
}
