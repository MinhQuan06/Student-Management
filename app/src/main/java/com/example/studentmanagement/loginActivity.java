package com.example.studentmanagement;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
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

import com.example.studentmanagement.model.LoginHistory;
import com.example.studentmanagement.util.SessionManager;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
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
            loginFailed.setVisibility(View.GONE);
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
        button.setEnabled(false);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        String uid = user.getUid();

                        FirebaseFirestore db = FirebaseFirestore.getInstance();
                        db.collection("user")
                                .document(uid)
                                .get()
                                .addOnSuccessListener(document -> {
                                    if (!document.exists()) {
                                        button.setEnabled(true);
                                        Toast.makeText(this, "User profile not found in database!", Toast.LENGTH_SHORT).show();
                                        auth.signOut();
                                        return;
                                    }

                                    String status = document.getString("status");
                                    if ("Locked".equalsIgnoreCase(status)) {
                                        button.setEnabled(true);
                                        Toast.makeText(this, "Your account is locked!", Toast.LENGTH_SHORT).show();
                                        auth.signOut();
                                        return;
                                    }

                                    String role = SessionManager.normalizeRole(document.getString("role"));
                                    SessionManager.saveUserRole(this, role);

                                    boolean isChecked = checkBox.isChecked();
                                    SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
                                    SharedPreferences.Editor editor = prefs.edit();

                                    if (isChecked) {
                                        editor.putBoolean("REMEMBER_ME", true);
                                        editor.putString("SAVED_EMAIL", email);
                                        editor.putString("SAVED_PASSWORD", password);
                                        editor.putBoolean("KEEP_SIGNED_IN", true);
                                    } else {
                                        editor.putBoolean("REMEMBER_ME", false);
                                        editor.remove("SAVED_EMAIL");
                                        editor.remove("SAVED_PASSWORD");
                                        editor.putBoolean("KEEP_SIGNED_IN", false);
                                    }
                                    editor.commit();

                                    recordLoginHistory(db, uid);

                                    Intent intent = new Intent(loginActivity.this, MainActivity.class);
                                    intent.putExtra("USER_ROLE", role);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    button.setEnabled(true);
                                    Toast.makeText(this, "Database error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    auth.signOut();
                                });
                    } else {
                        button.setEnabled(true);
                    }
                })
                .addOnFailureListener(e -> {
                    button.setEnabled(true);
                    loginFailed.setVisibility(View.VISIBLE);
                    Log.e("FIREBASE", "Error login", e);
                });
    }

    private void recordLoginHistory(FirebaseFirestore db, String uid) {
        DocumentReference historyRef = db.collection("user")
                .document(uid)
                .collection("login_history")
                .document();
        String deviceInfo = Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")";
        LoginHistory history = new LoginHistory(historyRef.getId(), uid, Timestamp.now(), deviceInfo);
        historyRef.set(history);
    }
}
