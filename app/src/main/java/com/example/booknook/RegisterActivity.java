package com.example.booknook;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private EditText etUsername;
    private EditText etEmail;
    private EditText etPassword;
    private Button btnEnter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnEnter = findViewById(R.id.btnEnter);

        String emailFromLogin = getIntent().getStringExtra("email");
        if (emailFromLogin != null) {
            etEmail.setText(emailFromLogin);
        }

        ImageButton back = findViewById(R.id.backButton);
        ImageHelper.load(ImageHelper.BACK_ICON_URL, back);
        back.setOnClickListener(v -> finish());

        btnEnter.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        String name = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(name)) {
            etUsername.setError("Enter a username");
            etUsername.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email");
            etEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("The password must have at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        btnEnter.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            saveProfile(user, name, email);
                        } else {
                            goToLogin();
                        }
                    } else {
                        btnEnter.setEnabled(true);
                        handleRegisterError(task.getException());
                    }
                });
    }

    private void saveProfile(FirebaseUser user, String name, String email) {
        UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build();
        user.updateProfile(request);

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("email", email);

        db.collection("users").document(user.getUid()).set(data)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Toast.makeText(this,
                                "Account created, but your profile couldn't be saved.",
                                Toast.LENGTH_LONG).show();
                    }
                    goToLogin();
                });
    }

    private void handleRegisterError(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            new AlertDialog.Builder(this)
                    .setTitle("Account already exists")
                    .setMessage("There is already an account with this email.")
                    .setPositiveButton("Sign in", (dialog, which) -> finish())
                    .setNegativeButton("Close", null)
                    .show();
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            etPassword.setError("The password is too weak");
            etPassword.requestFocus();
        } else {
            Toast.makeText(this, "Something went wrong. Check your connection and try again.",
                    Toast.LENGTH_LONG).show();
        }
    }


    private void goToLogin() {
        auth.signOut();
        Toast.makeText(this, "Account created. Please sign in.", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }


}