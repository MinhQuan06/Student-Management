package com.example.studentmanagement;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.example.studentmanagement.Adapter.MainPagerAdapter;
import com.example.studentmanagement.util.ImageUtils;
import com.example.studentmanagement.util.SessionManager;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class MainActivity extends AppCompatActivity {

    public static final int TAB_HOME = 0;
    public static final int TAB_STUDENTS = 1;
    public static final int TAB_USERS = 2;
    public static final int TAB_PROFILE = 3;

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private MainPagerAdapter adapter;
    private CardView cardHeaderAvatar;
    private TextView tvHeaderAvatarInitial;
    private ImageButton btnAvatar;
    private boolean isAdminUser;
    private ListenerRegistration userHeaderListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String intentRole = getIntent().getStringExtra("USER_ROLE");
        if (intentRole != null && !intentRole.isEmpty()) {
            SessionManager.saveUserRole(this, intentRole);
        }
        String currentRole = SessionManager.getUserRole(this);
        isAdminUser = SessionManager.canManageUsers(currentRole);

        tabLayout = findViewById(R.id.tablayout);
        viewPager = findViewById(R.id.viewPage2);
        cardHeaderAvatar = findViewById(R.id.cardHeaderAvatar);
        tvHeaderAvatarInitial = findViewById(R.id.tvHeaderAvatarInitial);
        btnAvatar = findViewById(R.id.btnAvatar);

        setupViewPager(isAdminUser);
        listenCurrentUserHeader();

        View.OnClickListener avatarMenuClickListener = v -> {
            PopupMenu popupMenu = new PopupMenu(MainActivity.this, cardHeaderAvatar);
            popupMenu.getMenuInflater().inflate(R.menu.menu_avatar, popupMenu.getMenu());

            popupMenu.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_change_password) {
                    showChangePasswordDialog();
                    return true;
                } else if (id == R.id.action_logout) {
                    showLogoutDialog();
                    return true;
                }
                return false;
            });

            popupMenu.show();
        };

        cardHeaderAvatar.setOnClickListener(avatarMenuClickListener);
        btnAvatar.setOnClickListener(avatarMenuClickListener);
    }

    private void setupViewPager(boolean includeUsersTab) {
        adapter = new MainPagerAdapter(this, includeUsersTab);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(
                tabLayout,
                viewPager,
                (tab, position) -> {
                    if (includeUsersTab) {
                        switch (position) {
                            case 0:
                                tab.setText("Home");
                                tab.setIcon(R.drawable.home);
                                break;
                            case 1:
                                tab.setText("Students");
                                tab.setIcon(R.drawable.ic_students);
                                break;
                            case 2:
                                tab.setText("Users");
                                tab.setIcon(R.drawable.ic_users);
                                break;
                            case 3:
                                tab.setText("Profile");
                                tab.setIcon(R.drawable.ic_profile);
                                break;
                        }
                    } else {
                        switch (position) {
                            case 0:
                                tab.setText("Home");
                                tab.setIcon(R.drawable.home);
                                break;
                            case 1:
                                tab.setText("Students");
                                tab.setIcon(R.drawable.ic_students);
                                break;
                            case 2:
                                tab.setText("Profile");
                                tab.setIcon(R.drawable.ic_profile);
                                break;
                        }
                    }
                }
        ).attach();
    }

    public void switchToTab(int tabConstant) {
        if (viewPager == null) return;
        if (tabConstant == TAB_HOME) {
            viewPager.setCurrentItem(0, true);
        } else if (tabConstant == TAB_STUDENTS) {
            viewPager.setCurrentItem(1, true);
        } else if (tabConstant == TAB_USERS && isAdminUser) {
            viewPager.setCurrentItem(2, true);
        } else if (tabConstant == TAB_PROFILE) {
            viewPager.setCurrentItem(isAdminUser ? 3 : 2, true);
        }
    }

    private void listenCurrentUserHeader() {
        FirebaseUser authUser = FirebaseAuth.getInstance().getCurrentUser();
        if (authUser == null) return;

        userHeaderListener = FirebaseFirestore.getInstance()
                .collection("user")
                .document(authUser.getUid())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null || !snapshot.exists() || isFinishing()) {
                        return;
                    }
                    String status = snapshot.getString("status");
                    if ("Locked".equalsIgnoreCase(status)) {
                        Toast.makeText(this, "Tài khoản của bạn đã bị khóa!", Toast.LENGTH_LONG).show();
                        forceLogout();
                        return;
                    }
                    String name = snapshot.getString("name");
                    if (name != null && !name.trim().isEmpty()) {
                        tvHeaderAvatarInitial.setText(String.valueOf(Character.toUpperCase(name.trim().charAt(0))));
                    } else {
                        tvHeaderAvatarInitial.setText("U");
                    }

                    String avatarBase64 = snapshot.getString("avatarBase64");
                    Bitmap bitmap = ImageUtils.base64ToBitmap(avatarBase64);
                    if (bitmap != null) {
                        btnAvatar.setImageBitmap(bitmap);
                        btnAvatar.setVisibility(View.VISIBLE);
                        tvHeaderAvatarInitial.setVisibility(View.GONE);
                    } else {
                        btnAvatar.setImageDrawable(null);
                        btnAvatar.setVisibility(View.GONE);
                        tvHeaderAvatarInitial.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void forceLogout() {
        SessionManager.clearSession(this);
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(MainActivity.this, loginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> forceLogout())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showChangePasswordDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        EditText edtOldPass = view.findViewById(R.id.edtOldPassword);
        EditText edtNewPass = view.findViewById(R.id.edtNewPassword);
        EditText edtConfirmPass = view.findViewById(R.id.edtConfirmPassword);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Đổi mật khẩu")
                .setView(view)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String oldPass = edtOldPass.getText().toString().trim();
                String newPass = edtNewPass.getText().toString().trim();
                String confirmPass = edtConfirmPass.getText().toString().trim();

                if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!newPass.equals(confirmPass)) {
                    Toast.makeText(this, "Mật khẩu xác nhận không khớp", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (newPass.length() < 6) {
                    Toast.makeText(this, "Mật khẩu mới phải từ 6 ký tự trở lên", Toast.LENGTH_SHORT).show();
                    return;
                }

                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user == null || user.getEmail() == null) {
                    Toast.makeText(this, "Không tìm thấy phiên đăng nhập", Toast.LENGTH_SHORT).show();
                    return;
                }

                btnSave.setEnabled(false);
                AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), oldPass);

                user.reauthenticate(credential).addOnCompleteListener(authTask -> {
                    if (authTask.isSuccessful()) {
                        user.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                            if (updateTask.isSuccessful()) {
                                Toast.makeText(MainActivity.this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            } else {
                                btnSave.setEnabled(true);
                                String msg = updateTask.getException() != null
                                        ? updateTask.getException().getMessage()
                                        : "Lỗi không xác định";
                                Toast.makeText(MainActivity.this, "Lỗi cập nhật: " + msg, Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        btnSave.setEnabled(true);
                        Toast.makeText(MainActivity.this, "Mật khẩu hiện tại không đúng!", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userHeaderListener != null) {
            userHeaderListener.remove();
        }
    }
}
