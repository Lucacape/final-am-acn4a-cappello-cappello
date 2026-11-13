package com.example.booknook;

import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;

public class Icons extends AppCompatActivity {

    protected void setupBottomBar() {
        findViewById(R.id.booksButton).setOnClickListener(v -> goTo(BookshelfActivity.class));
        findViewById(R.id.homeButton).setOnClickListener(v -> goTo(MainActivity.class));
        findViewById(R.id.profileButton).setOnClickListener(v -> goTo(AccountActivity.class));
    }

    private void goTo(Class<?> target) {
        if (this.getClass() == target) {
            return;
        }

        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }
}

