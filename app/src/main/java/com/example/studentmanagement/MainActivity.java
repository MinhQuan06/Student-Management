package com.example.studentmanagement;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.HashMap;
import java.util.Map;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Toast;

import com.example.studentmanagement.Adapter.MainPagerAdapter;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.Firebase.*;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private MainPagerAdapter adapter;
    private ImageButton btnAvatar;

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
        tabLayout = findViewById(R.id.tablayout);
        viewPager = findViewById(R.id.viewPage2);
        adapter = new MainPagerAdapter(this);
        viewPager.setAdapter(adapter);
        btnAvatar = findViewById(R.id.btnAvatar);

        new TabLayoutMediator(
                tabLayout,
                viewPager,
                (tab, position) -> {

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
                }
        ).attach();

        btnAvatar.setOnClickListener(v -> {
            // Khởi tạo PopupMenu neo ngay tại vị trí của nút btnAvatar
            PopupMenu popupMenu = new PopupMenu(MainActivity.this, v);
            popupMenu.getMenuInflater().inflate(R.menu.menu_avatar, popupMenu.getMenu());

            // Bắt sự kiện khi chọn từng mục trong menu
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

            // Hiển thị menu lên màn hình
            popupMenu.show();
        });
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    // Đăng xuất khỏi Firebase
                    FirebaseAuth.getInstance().signOut();

                    // Chuyển về màn hình đăng nhập và xóa lịch sử Activity
                    Intent intent = new Intent(MainActivity.this, loginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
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
                .setPositiveButton("Lưu", null) // Để null để tự kiểm soát việc đóng dialog khi nhập sai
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

                // TODO: Kiểm tra oldPass và cập nhật newPass vào Database của bạn tại đây
                // Ví dụ: boolean success = dbHelper.updatePassword(currentUserId, oldPass, newPass);
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null && user.getEmail() != null) {
                    // Vô hiệu hóa nút Lưu tạm thời để tránh bấm nhiều lần
                    btnSave.setEnabled(false);

                    // 1. Tạo thông tin xác thực bằng Email hiện tại + Mật khẩu cũ
                    AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), oldPass);

                    // 2. Xác thực lại mật khẩu cũ với Firebase
                    user.reauthenticate(credential).addOnCompleteListener(authTask -> {
                        if (authTask.isSuccessful()) {
                            // 3. Mật khẩu cũ đúng -> Tiến hành cập nhật mật khẩu mới
                            user.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                                if (updateTask.isSuccessful()) {
                                    Toast.makeText(MainActivity.this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                } else {
                                    btnSave.setEnabled(true);
                                    Toast.makeText(MainActivity.this, "Lỗi cập nhật: " + updateTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            // Mật khẩu cũ sai
                            btnSave.setEnabled(true);
                            Toast.makeText(MainActivity.this, "Mật khẩu hiện tại không đúng!", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                dialog.dismiss(); // Chỉ đóng hộp thoại khi mọi thứ hợp lệ
            });
        });

        dialog.show();
    }
}
