package com.example.studentmanagement;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.studentmanagement.model.LoginHistory;
import com.example.studentmanagement.util.SessionManager;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class LauncherActivity extends AppCompatActivity {

    private boolean isReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        splashScreen.setKeepOnScreenCondition(() -> !isReady);

        super.onCreate(savedInstanceState);
        checkLogin();
    }

    private void checkLogin() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        boolean isKeepSignedIn = prefs.getBoolean("KEEP_SIGNED_IN", false);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (!isKeepSignedIn || user == null) {
            if (user != null) {
                FirebaseAuth.getInstance().signOut();
            }
            navigateTo(loginActivity.class, null);
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("user")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        FirebaseAuth.getInstance().signOut();
                        navigateTo(loginActivity.class, null);
                        return;
                    }

                    String status = document.getString("status");
                    if ("Locked".equalsIgnoreCase(status)) {
                        FirebaseAuth.getInstance().signOut();
                        navigateTo(loginActivity.class, null);
                        return;
                    }

                    String role = SessionManager.normalizeRole(document.getString("role"));
                    SessionManager.saveUserRole(this, role);

                    DocumentReference historyRef = db.collection("user")
                            .document(user.getUid())
                            .collection("login_history")
                            .document();
                    String deviceInfo = Build.MANUFACTURER + " " + Build.MODEL + " (Auto-login)";
                    historyRef.set(new LoginHistory(historyRef.getId(), user.getUid(), Timestamp.now(), deviceInfo));

                    navigateTo(MainActivity.class, role);
                })
                .addOnFailureListener(e -> navigateTo(loginActivity.class, null));
    }

    private void navigateTo(Class<?> destination, String role) {
        Intent intent = new Intent(this, destination);
        if (role != null) {
            intent.putExtra("USER_ROLE", role);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        isReady = true;
        finish();
    }
}
