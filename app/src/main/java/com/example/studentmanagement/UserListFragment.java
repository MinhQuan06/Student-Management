package com.example.studentmanagement;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmanagement.Adapter.LoginHistoryAdapter;
import com.example.studentmanagement.Adapter.UserAdapter;
import com.example.studentmanagement.model.LoginHistory;
import com.example.studentmanagement.model.User;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class UserListFragment extends Fragment {

    private static final String SECONDARY_APP_NAME = "SecondaryAuthApp";
    private static final String[] ROLES = {"Admin", "Manager", "Employee"};
    private static final String[] STATUSES = {"Normal", "Locked"};

    private RecyclerView rvUsers;
    private TextView tvUserCount, tvEmptyUsers;
    private EditText edtSearchUser;
    private FloatingActionButton fabAddUser;

    private FirebaseFirestore db;
    private ListenerRegistration usersListener;
    private UserAdapter adapter;
    private final List<User> allUsers = new ArrayList<>();

    public UserListFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_user_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvUsers = view.findViewById(R.id.rvUsers);
        tvUserCount = view.findViewById(R.id.tvUserCount);
        tvEmptyUsers = view.findViewById(R.id.tvEmptyUsers);
        edtSearchUser = view.findViewById(R.id.edtSearchUser);
        fabAddUser = view.findViewById(R.id.fabAddUser);

        db = FirebaseFirestore.getInstance();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String currentUid = currentUser != null ? currentUser.getUid() : null;

        adapter = new UserAdapter(currentUid, new UserAdapter.OnUserActionListener() {
            @Override
            public void onEdit(User user) {
                showUserFormDialog(user);
            }

            @Override
            public void onDelete(User user) {
                confirmDeleteUser(user);
            }

            @Override
            public void onViewHistory(User user) {
                showLoginHistoryDialog(user);
            }
        });

        rvUsers.setLayoutManager(new LinearLayoutManager(getContext()));
        rvUsers.setAdapter(adapter);

        edtSearchUser.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        fabAddUser.setOnClickListener(v -> showUserFormDialog(null));
        listenUsers();
    }

    private void listenUsers() {
        usersListener = db.collection("user").addSnapshotListener((snapshots, error) -> {
            if (error != null || snapshots == null || !isAdded()) return;

            allUsers.clear();
            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                User user = doc.toObject(User.class);
                if (user != null) {
                    user.setId(doc.getId());
                    if (user.getUserID() == null || user.getUserID().isEmpty()) {
                        user.setUserID(doc.getId());
                    }
                    allUsers.add(user);
                }
            }
            applyFilter();
        });
    }

    private void applyFilter() {
        String query = edtSearchUser.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<User> filtered = new ArrayList<>();
        for (User u : allUsers) {
            if (query.isEmpty()
                    || containsIgnoreCase(u.getName(), query)
                    || containsIgnoreCase(u.getEmail(), query)
                    || containsIgnoreCase(u.getPhone(), query)
                    || containsIgnoreCase(u.getRole(), query)
                    || containsIgnoreCase(u.getStatus(), query)) {
                filtered.add(u);
            }
        }

        adapter.submitList(filtered);
        tvUserCount.setText(filtered.size() + " users");
        tvEmptyUsers.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean containsIgnoreCase(String field, String query) {
        return field != null && field.toLowerCase(Locale.getDefault()).contains(query);
    }

    private void showUserFormDialog(@Nullable User existingUser) {
        if (getContext() == null) return;
        boolean isEdit = existingUser != null;

        View formView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_user_form, null);
        EditText edtName = formView.findViewById(R.id.edtUserName);
        EditText edtEmail = formView.findViewById(R.id.edtUserEmail);
        EditText edtPassword = formView.findViewById(R.id.edtUserPassword);
        EditText edtAge = formView.findViewById(R.id.edtUserAge);
        EditText edtPhone = formView.findViewById(R.id.edtUserPhone);
        Spinner spnRole = formView.findViewById(R.id.spnUserRole);
        Spinner spnStatus = formView.findViewById(R.id.spnUserStatus);

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_dropdown_item, ROLES);
        spnRole.setAdapter(roleAdapter);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_dropdown_item, STATUSES);
        spnStatus.setAdapter(statusAdapter);

        if (isEdit) {
            edtName.setText(existingUser.getName());
            edtEmail.setText(existingUser.getEmail());
            edtEmail.setEnabled(false);
            edtPassword.setVisibility(View.GONE);
            edtAge.setText(String.valueOf(existingUser.getAge()));
            edtPhone.setText(existingUser.getPhone());

            for (int i = 0; i < ROLES.length; i++) {
                if (ROLES[i].equalsIgnoreCase(existingUser.getRole())) {
                    spnRole.setSelection(i);
                    break;
                }
            }
            for (int i = 0; i < STATUSES.length; i++) {
                if (STATUSES[i].equalsIgnoreCase(existingUser.getStatus())) {
                    spnStatus.setSelection(i);
                    break;
                }
            }
        } else {
            spnRole.setSelection(2); // Default Employee
            spnStatus.setSelection(0); // Default Normal
        }

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle(isEdit ? "Update User" : "Add New User")
                .setView(formView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String name = edtName.getText().toString().trim();
                String email = edtEmail.getText().toString().trim();
                String password = edtPassword.getText().toString().trim();
                String ageStr = edtAge.getText().toString().trim();
                String phone = edtPhone.getText().toString().trim();
                String role = (String) spnRole.getSelectedItem();
                String status = (String) spnStatus.getSelectedItem();

                if (name.isEmpty() || ageStr.isEmpty() || phone.isEmpty() || (!isEdit && (email.isEmpty() || password.isEmpty()))) {
                    Toast.makeText(getContext(), "Please fill in all required fields", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!isEdit && password.length() < 6) {
                    Toast.makeText(getContext(), "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                    return;
                }

                int age;
                try {
                    age = Integer.parseInt(ageStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "Invalid age", Toast.LENGTH_SHORT).show();
                    return;
                }

                btnSave.setEnabled(false);
                if (isEdit) {
                    updateUser(existingUser.getId(), name, age, phone, role, status, dialog, btnSave);
                } else {
                    createUserWithSecondaryAuth(name, email, password, age, phone, role, status, dialog, btnSave);
                }
            });
        });

        dialog.show();
    }

    private void createUserWithSecondaryAuth(String name, String email, String password, int age,
                                             String phone, String role, String status,
                                             AlertDialog dialog, Button btnSave) {
        if (getContext() == null) return;
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance(SECONDARY_APP_NAME);
        } catch (IllegalStateException e) {
            FirebaseOptions options = FirebaseApp.getInstance().getOptions();
            secondaryApp = FirebaseApp.initializeApp(getContext().getApplicationContext(), options, SECONDARY_APP_NAME);
        }

        FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp);
        secondaryAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser created = authResult.getUser();
                    if (created == null) {
                        btnSave.setEnabled(true);
                        return;
                    }
                    String uid = created.getUid();
                    User newUser = new User(uid, uid, name, email, phone, age, status, role);
                    db.collection("user").document(uid).set(newUser)
                            .addOnSuccessListener(aVoid -> {
                                secondaryAuth.signOut();
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "User created successfully!", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                }
                            })
                            .addOnFailureListener(e -> {
                                secondaryAuth.signOut();
                                btnSave.setEnabled(true);
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "Firestore error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Auth error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateUser(String uid, String name, int age, String phone, String role, String status,
                            AlertDialog dialog, Button btnSave) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("age", age);
        updates.put("phone", phone);
        updates.put("role", role);
        updates.put("status", status);

        db.collection("user").document(uid).update(updates)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "User updated!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDeleteUser(User user) {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("Delete User")
                .setMessage("Are you sure you want to delete \"" + user.getName() + "\"? They will no longer be able to sign in.")
                .setPositiveButton("Delete", (dialog, which) ->
                        db.collection("user").document(user.getId()).delete()
                                .addOnSuccessListener(aVoid -> {
                                    if (isAdded()) {
                                        Toast.makeText(getContext(), "User deleted", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (isAdded()) {
                                        Toast.makeText(getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLoginHistoryDialog(User user) {
        if (getContext() == null) return;
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_login_history, null);
        RecyclerView rvHistory = view.findViewById(R.id.rvLoginHistory);
        TextView tvEmpty = view.findViewById(R.id.tvHistoryEmpty);

        LoginHistoryAdapter historyAdapter = new LoginHistoryAdapter();
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        rvHistory.setAdapter(historyAdapter);

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle("Login History - " + (user.getName() != null ? user.getName() : "User"))
                .setView(view)
                .setPositiveButton("Close", null)
                .create();

        db.collection("user")
                .document(user.getId())
                .collection("login_history")
                .orderBy("loginTime", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;
                    List<LoginHistory> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        LoginHistory h = doc.toObject(LoginHistory.class);
                        if (h != null) {
                            list.add(h);
                        }
                    }
                    historyAdapter.submitList(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Error loading history: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });

        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (usersListener != null) {
            usersListener.remove();
        }
    }
}
