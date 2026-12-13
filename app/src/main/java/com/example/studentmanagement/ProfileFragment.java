package com.example.studentmanagement;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.example.studentmanagement.model.User;
import com.example.studentmanagement.util.ImageUtils;
import com.example.studentmanagement.util.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private TextView tvName, tvRole, tvUserId, tvAge, tvPhone, tvStatus, tvProfileAvatar;
    private CardView cardProfileAvatar;
    private ImageView ivProfileAvatar;
    private ImageButton btnChangeAvatar;
    private Button btnEditProfile;

    private FirebaseFirestore db;
    private ListenerRegistration profileListener;
    private String currentUid;
    private User currentUserData;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePickedAvatar);

    public ProfileFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvName = view.findViewById(R.id.tvProfileName);
        tvRole = view.findViewById(R.id.tvProfileRole);
        tvUserId = view.findViewById(R.id.tvProfileUserID);
        tvAge = view.findViewById(R.id.tvProfileAge);
        tvPhone = view.findViewById(R.id.tvProfilePhone);
        tvStatus = view.findViewById(R.id.tvProfileStatus);
        tvProfileAvatar = view.findViewById(R.id.tvProfileAvatar);
        cardProfileAvatar = view.findViewById(R.id.cardProfileAvatar);
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar);
        btnChangeAvatar = view.findViewById(R.id.btnChangeAvatar);
        btnEditProfile = view.findViewById(R.id.btnEditProfile);

        db = FirebaseFirestore.getInstance();
        loadUserProfile();

        // Tất cả vai trò (Admin, Manager, Employee) đều được đổi ảnh đại diện
        btnChangeAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());
    }

    private void handlePickedAvatar(@Nullable Uri uri) {
        if (uri == null || currentUid == null || getContext() == null) return;

        String base64 = ImageUtils.uriToBase64(getContext(), uri);
        if (base64 == null) {
            Toast.makeText(getContext(), "Không thể đọc ảnh đã chọn", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("user").document(currentUid)
                .update("avatarBase64", base64)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Đã cập nhật ảnh đại diện!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Lỗi cập nhật ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadUserProfile() {
        FirebaseUser authUser = FirebaseAuth.getInstance().getCurrentUser();
        if (authUser == null) return;

        currentUid = authUser.getUid();
        DocumentReference docRef = db.collection("user").document(currentUid);

        profileListener = docRef.addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null || !snapshot.exists() || !isAdded()) {
                return;
            }

            currentUserData = snapshot.toObject(User.class);
            if (currentUserData != null) {
                String name = currentUserData.getName() != null ? currentUserData.getName() : "User";
                tvName.setText(name);
                tvRole.setText(SessionManager.normalizeRole(currentUserData.getRole()));

                String uidText = currentUserData.getUserID();
                if (uidText == null || uidText.isEmpty()) {
                    uidText = currentUid;
                }
                tvUserId.setText(uidText);
                tvAge.setText(currentUserData.getAge() + " years old");
                tvPhone.setText(currentUserData.getPhone() != null ? currentUserData.getPhone() : "-");
                tvStatus.setText(currentUserData.getStatus() != null ? currentUserData.getStatus() : "Normal");

                if (!name.isEmpty()) {
                    tvProfileAvatar.setText(String.valueOf(Character.toUpperCase(name.charAt(0))));
                }

                Bitmap avatarBitmap = ImageUtils.base64ToBitmap(currentUserData.getAvatarBase64());
                if (avatarBitmap != null) {
                    ivProfileAvatar.setImageBitmap(avatarBitmap);
                    cardProfileAvatar.setVisibility(View.VISIBLE);
                    tvProfileAvatar.setVisibility(View.GONE);
                } else {
                    cardProfileAvatar.setVisibility(View.GONE);
                    tvProfileAvatar.setVisibility(View.VISIBLE);
                }

                // Chỉ Admin được sửa thông tin tài khoản; Manager/Employee chỉ được đổi ảnh đại diện
                if (SessionManager.canEditOwnProfile(currentUserData.getRole())) {
                    btnEditProfile.setVisibility(View.VISIBLE);
                } else {
                    btnEditProfile.setVisibility(View.GONE);
                }
            }
        });
    }

    private void showEditProfileDialog() {
        if (currentUserData == null || getContext() == null) return;

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        EditText edtName = new EditText(getContext());
        edtName.setHint("Full Name");
        edtName.setText(currentUserData.getName());
        layout.addView(edtName);

        EditText edtAge = new EditText(getContext());
        edtAge.setHint("Age");
        edtAge.setInputType(InputType.TYPE_CLASS_NUMBER);
        edtAge.setText(String.valueOf(currentUserData.getAge()));
        layout.addView(edtAge);

        EditText edtPhone = new EditText(getContext());
        edtPhone.setHint("Phone Number");
        edtPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        edtPhone.setText(currentUserData.getPhone());
        layout.addView(edtPhone);

        new AlertDialog.Builder(getContext())
                .setTitle("Edit Profile")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = edtName.getText().toString().trim();
                    String ageStr = edtAge.getText().toString().trim();
                    String newPhone = edtPhone.getText().toString().trim();

                    if (newName.isEmpty() || ageStr.isEmpty() || newPhone.isEmpty()) {
                        Toast.makeText(getContext(), "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int newAge;
                    try {
                        newAge = Integer.parseInt(ageStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(getContext(), "Tuổi không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    updateUserProfile(newName, newAge, newPhone);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateUserProfile(String newName, int newAge, String newPhone) {
        if (currentUid == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", newName);
        updates.put("age", newAge);
        updates.put("phone", newPhone);

        db.collection("user").document(currentUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (profileListener != null) {
            profileListener.remove();
        }
    }
}
