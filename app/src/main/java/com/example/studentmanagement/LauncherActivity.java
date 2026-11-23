package com.example.studentmanagement;

import static android.content.Context.MODE_PRIVATE;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.studentmanagement.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LauncherActivity extends AppCompatActivity {

    private boolean isReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SplashScreen splashScreen =
                SplashScreen.installSplashScreen(this);

        splashScreen.setKeepOnScreenCondition(
                () -> !isReady
        );

        super.onCreate(savedInstanceState);

        checkLogin();
    }

    private void checkLogin() {

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        boolean isKeepSignedIn = prefs.getBoolean("KEEP_SIGNED_IN", false);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        // Nếu không chọn "Keep me signed in" hoặc chưa có user -> Đăng xuất và về trang Login
        if (!isKeepSignedIn || user == null) {
            if (user != null) {
                FirebaseAuth.getInstance().signOut();
            }
            navigateTo(loginActivity.class);
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("user")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        FirebaseAuth.getInstance().signOut();
                        navigateTo(loginActivity.class);
                        return;
                    }

                    String status = document.getString("status");

                    if ("Locked".equalsIgnoreCase(status)) {
                        FirebaseAuth.getInstance().signOut();
                        navigateTo(loginActivity.class);
                        return;
                    }

                    navigateTo(MainActivity.class);
                })
                .addOnFailureListener(e -> {
                    // Không cho truy cập khi chưa xác minh được
                    // trạng thái tài khoản.
                    navigateTo(loginActivity.class);
                });
    }

    private void navigateTo(Class<?> destination) {

        Intent intent = new Intent(this, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        isReady = true;
        finish();
    }
}