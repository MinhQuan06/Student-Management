package com.example.studentmanagement;

import static android.content.Context.MODE_PRIVATE;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class loginActivity extends AppCompatActivity {

    EditText edtEmail, edtPassword;
    Button button;
    CheckBox checkBox;
    TextView loginFailed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        button = findViewById(R.id.btnSignIn);
        checkBox = findViewById(R.id.cbRemember);
        loginFailed = findViewById(R.id.loginFailed);

        // Đọc thông tin đã lưu từ lần đăng nhập trước
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        boolean isRemembered = prefs.getBoolean("REMEMBER_ME", false);

        if (isRemembered) {
            String savedEmail = prefs.getString("SAVED_EMAIL", "");
            String savedPassword = prefs.getString("SAVED_PASSWORD", "");

            edtEmail.setText(savedEmail);
            edtPassword.setText(savedPassword);
            checkBox.setChecked(true);
        }

        button.setOnClickListener(v -> {
            String email = edtEmail.getText().toString().trim();
            String password = edtPassword.getText().toString().trim();

            if (TextUtils.isEmpty(email)) {
                edtEmail.setError("Email is required");
                return;
            }

            if (TextUtils.isEmpty(password)) {
                edtPassword.setError("Password is required");
                return;
            }

            login(email, password);
        });
    }

    private void login(String email, String password) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        String uid = user.getUid();

                        // Kiểm tra thông tin user trên Firestore (đồng bộ với LauncherActivity)
                        FirebaseFirestore.getInstance()
                                .collection("user") //  Firebase Console tên collection là "user"
                                .document(uid)
                                .get()
                                .addOnSuccessListener(document -> {
                                    if (!document.exists()) {
                                        Toast.makeText(this, "User profile not found in database!", Toast.LENGTH_SHORT).show();
                                        auth.signOut();
                                        return;
                                    }

                                    String status = document.getString("status");
                                    if ("Locked".equalsIgnoreCase(status)) {
                                        Toast.makeText(this, "Your account is locked!", Toast.LENGTH_SHORT).show();
                                        auth.signOut();
                                        return;
                                    }

                                    // 1. Lưu SharedPreferences TRƯỚC khi chuyển Activity
                                    String role = document.getString("role");

                                    boolean isChecked = checkBox.isChecked();
                                    SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
                                    SharedPreferences.Editor editor = prefs.edit();

                                    if (isChecked) {
                                        editor.putBoolean("REMEMBER_ME", true);
                                        editor.putString("SAVED_EMAIL", email);
                                        editor.putString("SAVED_PASSWORD", password);
                                        editor.putBoolean("KEEP_SIGNED_IN", true); // Nếu bạn vẫn giữ auto-login ở LauncherActivity
                                    } else {
                                        // Nếu người dùng bỏ tick -> Xóa thông tin đã lưu
                                        editor.putBoolean("REMEMBER_ME", false);
                                        editor.remove("SAVED_EMAIL");
                                        editor.remove("SAVED_PASSWORD");
                                        editor.putBoolean("KEEP_SIGNED_IN", false);
                                    }

                                    editor.commit(); // Dùng commit() để đảm bảo ghi xong trước khi chuyển Activity

                                    Intent intent = new Intent(loginActivity.this, MainActivity.class);
                                    intent.putExtra("USER_ROLE", role);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Database error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    auth.signOut();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    loginFailed.setVisibility(View.VISIBLE);
                    Log.e("FIREBASE", "Error login", e);
                });
    }
}