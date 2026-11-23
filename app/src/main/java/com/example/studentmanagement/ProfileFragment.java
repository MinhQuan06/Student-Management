package com.example.studentmanagement;

import static java.security.AccessController.getContext;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studentmanagement.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private TextView tvName, tvRole, tvUserId, tvAge, tvPhone, tvStatus;
    private Button btnEditProfile;

    private FirebaseFirestore db;
    private ListenerRegistration profileListener;
    private String currentUid;
    private User currentUserData;

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 1. Ánh xạ View (Đổi lại ID cho khớp với file fragment_profile.xml của bạn)
        tvName = view.findViewById(R.id.tvProfileName);
        tvRole = view.findViewById(R.id.tvProfileRole);
        tvUserId = view.findViewById(R.id.tvProfileUserID);
        tvAge = view.findViewById(R.id.tvProfileAge);
        tvPhone = view.findViewById(R.id.tvProfilePhone);
        tvStatus = view.findViewById(R.id.tvProfileStatus);
        btnEditProfile = view.findViewById(R.id.btnEditProfile);

        // 2. Khởi tạo Firestore và tải dữ liệu
        db = FirebaseFirestore.getInstance();
        loadUserProfile();

        // 3. Bắt sự kiện nút Edit Profile
        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());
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
                tvName.setText(currentUserData.getName());
                tvRole.setText(currentUserData.getRole());
                String uidText = currentUserData.getUserID();
                if (uidText == null || uidText.isEmpty()) {
                    uidText = currentUid; // Lấy luôn UID từ Firebase Auth / Document ID
                }
                tvUserId.setText(uidText);
                tvAge.setText(currentUserData.getAge() + " years old");
                tvPhone.setText(currentUserData.getPhone());
                tvStatus.setText(currentUserData.getStatus());

                // Employee chỉ được xem, không được sửa thông tin (trừ ảnh đại diện)
                if ("Employee".equalsIgnoreCase(currentUserData.getRole())) {
                    btnEditProfile.setVisibility(View.GONE);
                } else {
                    btnEditProfile.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void showEditProfileDialog() {
        if (currentUserData == null || getContext() == null) return;


        // Tạo layout nhanh cho Dialog bằng code (hoặc bạn có thể dùng file XML riêng)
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

                    int newAge = Integer.parseInt(ageStr);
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
        // Ngắt lắng nghe Firestore khi rời khỏi Fragment để tránh rò rỉ bộ nhớ
        if (profileListener != null) {
            profileListener.remove();
        }
    }
}