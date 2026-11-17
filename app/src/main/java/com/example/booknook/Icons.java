package com.example.booknook;

import android.app.AlertDialog;
import android.content.Intent;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class Icons extends AppCompatActivity {

    protected void setupBottomBar() {
        findViewById(R.id.booksButton).setOnClickListener(v -> goTo(BookshelfActivity.class));
        findViewById(R.id.homeButton).setOnClickListener(v -> goTo(MainActivity.class));
        findViewById(R.id.profileButton).setOnClickListener(v -> goTo(AccountActivity.class));
        findViewById(R.id.loginButton).setOnClickListener(v -> goTo(LoginActivity.class));

        setupLoginButton();
    }

    private void goTo(Class<?> target) {
        if (this.getClass() == target) {
            return;
        }

        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    protected void setupLoginButton() {
        ImageButton loginButton = findViewById(R.id.loginButton);
        if (loginButton == null) return;


        ImageHelper.load(ImageHelper.LOGIN_ICON_URL, loginButton);

        loginButton.setOnClickListener(v -> {
            FirebaseAuth auth = FirebaseAuth.getInstance();


            if (auth.getCurrentUser() == null) {
                startActivity(new Intent(this, LoginActivity.class));
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Log out")
                        .setMessage("Do you want to Log out?")
                        .setPositiveButton("Log out", (dialog, which) -> {
                            auth.signOut();
                            recreate();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });

    }
}

