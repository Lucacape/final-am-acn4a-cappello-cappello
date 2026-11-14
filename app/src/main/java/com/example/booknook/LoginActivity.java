package com.example.booknook;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;


public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private EditText etEmail;
    private EditText etPassword;
    private Button btnEnter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnEnter = findViewById(R.id.btnEnter);
        TextView tvCreateAccount = findViewById(R.id.tvCreateAccount);

        ImageButton back = findViewById(R.id.backButton);
        ImageHelper.load(ImageHelper.BACK_ICON_URL, back);
        back.setOnClickListener(v -> finish());

        btnEnter.setOnClickListener(v -> loginUser());
        tvCreateAccount.setOnClickListener(v -> goToRegister(null));
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email");
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter your password");
            etPassword.requestFocus();
            return;
        }

        btnEnter.setEnabled(false);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnEnter.setEnabled(true);
                    if (task.isSuccessful()) {
                        goToMain();
                    } else {
                        handleLoginError(task.getException(), email);
                    }
                });
    }

    private void handleLoginError(Exception e, String email) {
        if (e instanceof FirebaseAuthInvalidUserException) {
            Toast.makeText(this, "No account found. Let's create one.", Toast.LENGTH_SHORT).show();
            goToRegister(email);
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            new AlertDialog.Builder(this)
                    .setTitle("Couldn't sign in")
                    .setMessage("The email or password is incorrect, or the account doesn't exist yet.")
                    .setPositiveButton("Create account", (dialog, which) -> goToRegister(email))
                    .setNegativeButton("Try again", null)
                    .show();
        } else {
            Toast.makeText(this, "Something went wrong. Check your connection and try again.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void goToRegister(String email) {
        Intent intent = new Intent(this, RegisterActivity.class);
        if (email != null && !email.isEmpty()) {
            intent.putExtra("email", email);
        }
        startActivity(intent);
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}









