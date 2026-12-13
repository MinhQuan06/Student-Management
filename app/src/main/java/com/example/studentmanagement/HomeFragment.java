package com.example.studentmanagement;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studentmanagement.util.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class HomeFragment extends Fragment {

    private TextView tvGreeting, tvRoleSubtitle, tvStatStudents, tvStatUsers;
    private LinearLayout cardStatUsers, btnQuickStudents, btnQuickUsers, btnQuickProfile;

    private FirebaseFirestore db;
    private ListenerRegistration userDocListener, studentsCountListener, usersCountListener;

    public HomeFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvGreeting = view.findViewById(R.id.tvHomeGreeting);
        tvRoleSubtitle = view.findViewById(R.id.tvHomeRoleSubtitle);
        tvStatStudents = view.findViewById(R.id.tvStatStudents);
        tvStatUsers = view.findViewById(R.id.tvStatUsers);
        cardStatUsers = view.findViewById(R.id.cardStatUsers);
        btnQuickStudents = view.findViewById(R.id.btnQuickStudents);
        btnQuickUsers = view.findViewById(R.id.btnQuickUsers);
        btnQuickProfile = view.findViewById(R.id.btnQuickProfile);

        db = FirebaseFirestore.getInstance();
        String role = SessionManager.getUserRole(getContext());
        boolean isAdmin = SessionManager.canManageUsers(role);

        tvRoleSubtitle.setText("Role: " + role);
        cardStatUsers.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        btnQuickUsers.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

        btnQuickStudents.setOnClickListener(v -> navigateTab(MainActivity.TAB_STUDENTS));
        btnQuickUsers.setOnClickListener(v -> navigateTab(MainActivity.TAB_USERS));
        btnQuickProfile.setOnClickListener(v -> navigateTab(MainActivity.TAB_PROFILE));

        loadRealtimeDashboard(isAdmin);
    }

    private void navigateTab(int tab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchToTab(tab);
        }
    }

    private void loadRealtimeDashboard(boolean isAdmin) {
        FirebaseUser authUser = FirebaseAuth.getInstance().getCurrentUser();
        if (authUser != null) {
            userDocListener = db.collection("user").document(authUser.getUid())
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null || snapshot == null || !snapshot.exists() || !isAdded()) return;
                        String name = snapshot.getString("name");
                        String role = SessionManager.normalizeRole(snapshot.getString("role"));
                        tvGreeting.setText("Welcome, " + (name != null && !name.isEmpty() ? name : "User") + "!");
                        tvRoleSubtitle.setText("Role: " + role);
                    });
        }

        studentsCountListener = db.collection("students")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null || !isAdded()) return;
                    tvStatStudents.setText(String.valueOf(snapshots.size()));
                });

        if (isAdmin) {
            usersCountListener = db.collection("user")
                    .addSnapshotListener((snapshots, error) -> {
                        if (error != null || snapshots == null || !isAdded()) return;
                        tvStatUsers.setText(String.valueOf(snapshots.size()));
                    });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (userDocListener != null) userDocListener.remove();
        if (studentsCountListener != null) studentsCountListener.remove();
        if (usersCountListener != null) usersCountListener.remove();
    }
}
