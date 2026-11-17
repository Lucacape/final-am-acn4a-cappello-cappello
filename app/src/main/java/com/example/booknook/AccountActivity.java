package com.example.booknook;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class AccountActivity extends Icons {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private EditText etUsername;
    private EditText etEmail;
    private EditText etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);
        setupBottomBar();

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnEditUsername).setOnClickListener(v -> editUsername());
        findViewById(R.id.btnEditEmail).setOnClickListener(v -> editEmail());
        findViewById(R.id.btnEditPassword).setOnClickListener(v -> editPassword());
        findViewById(R.id.btnDeleteAccount).setOnClickListener(v -> confirmDeleteAccount());

        loadAccount();
    }


    private void loadAccount() {
        FirebaseUser user = auth.getCurrentUser();


        if (user == null) {
            Toast.makeText(this, "Log in to see your account.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        etEmail.setText(user.getEmail());
        etPassword.setText("********");

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    String username = doc.getString("username");
                    etUsername.setText(username != null ? username : "");
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Your username couldn't be loaded.", Toast.LENGTH_SHORT).show());
    }



    private void editUsername() {
        EditText input = field("New username", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        input.setText(etUsername.getText());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("Edit username")
                .setView(dialogLayout(input))
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    FirebaseUser user = auth.getCurrentUser();

                    if (newName.isEmpty()) {
                        Toast.makeText(this, "The username can't be empty.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (user == null) return;

                    Map<String, Object> data = new HashMap<>();
                    data.put("username", newName);


                    db.collection("users").document(user.getUid())
                            .set(data, SetOptions.merge())
                            .addOnSuccessListener(unused -> {
                                etUsername.setText(newName);
                                Toast.makeText(this, "Username updated.", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "The username couldn't be updated.", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }



    @SuppressWarnings("deprecation")
    private void editEmail() {
        EditText newEmail = field("New email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText currentPass = field("Current password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Edit email")
                .setView(dialogLayout(newEmail, currentPass))
                .setPositiveButton("Save", (dialog, which) -> {
                    String email = newEmail.getText().toString().trim();
                    String pass = currentPass.getText().toString();

                    if (email.isEmpty() || pass.isEmpty()) {
                        Toast.makeText(this, "Fill in both fields.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    reauthenticate(pass, user ->
                            user.updateEmail(email)
                                    .addOnSuccessListener(unused -> {
                                        etEmail.setText(email);
                                        Toast.makeText(this, "Email updated.", Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(this, "The email couldn't be updated: " + e.getMessage(), Toast.LENGTH_LONG).show()));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }



    private void editPassword() {
        EditText currentPass = field("Current password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText newPass = field("New password (6+ characters)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(dialogLayout(currentPass, newPass))
                .setPositiveButton("Save", (dialog, which) -> {
                    String current = currentPass.getText().toString();
                    String fresh = newPass.getText().toString();

                    if (current.isEmpty() || fresh.length() < 6) {
                        Toast.makeText(this, "The new password needs at least 6 characters.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    reauthenticate(current, user ->
                            user.updatePassword(fresh)
                                    .addOnSuccessListener(unused ->
                                            Toast.makeText(this, "Password updated.", Toast.LENGTH_SHORT).show())
                                    .addOnFailureListener(e ->
                                            Toast.makeText(this, "The password couldn't be updated.", Toast.LENGTH_SHORT).show()));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }





    private void confirmDeleteAccount() {
        TextView warning = new TextView(this);
        warning.setText("This will permanently delete your account and all your books. Enter your password to confirm.");
        EditText pass = field("Current password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Delete account")
                .setView(dialogLayout(warning, pass))
                .setPositiveButton("Delete", (dialog, which) -> {
                    String password = pass.getText().toString();
                    if (password.isEmpty()) {
                        Toast.makeText(this, "Enter your password.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    reauthenticate(password, this::deleteAccountData);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    private void deleteAccountData(FirebaseUser user) {
        String uid = user.getUid();

        db.collection("users").document(uid).collection("books").get()
                .addOnSuccessListener(snapshot -> {
                    WriteBatch batch = db.batch();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.delete(db.collection("users").document(uid));

                    batch.commit()
                            .addOnSuccessListener(unused ->
                                    user.delete()
                                            .addOnSuccessListener(done -> {
                                                Toast.makeText(this, "Your account was deleted.", Toast.LENGTH_SHORT).show();
                                                Intent intent = new Intent(this, MainActivity.class);
                                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                                startActivity(intent);
                                            })
                                            .addOnFailureListener(e ->
                                                    Toast.makeText(this, "The account couldn't be deleted.", Toast.LENGTH_SHORT).show()))
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Your data couldn't be deleted.", Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Your data couldn't be deleted.", Toast.LENGTH_SHORT).show());
    }



    private interface UserAction {
        void run(FirebaseUser user);
    }

    private void reauthenticate(String password, UserAction onSuccess) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) return;

        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> onSuccess.run(user))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Wrong password.", Toast.LENGTH_SHORT).show());
    }


    private EditText field(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(inputType);
        return input;
    }


    private LinearLayout dialogLayout(View... views) {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad, pad, 0);

        for (View v : views) {
            layout.addView(v);
        }
        return layout;
    }
}