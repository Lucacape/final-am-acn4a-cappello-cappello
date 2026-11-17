package com.example.booknook;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class BookshelfActivity extends Icons {

    private static final int BOOKS_PER_SHELF = 3;

    private LinearLayout shelvesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookshelf);
        setupBottomBar();

        shelvesContainer = findViewById(R.id.shelvesContainer);
    }

    @Override
    protected void onResume() {
        super.onResume();

        @SuppressWarnings("unchecked")
        ArrayList<Book> received = (ArrayList<Book>) getIntent().getSerializableExtra("books");

        if (received != null) {
            showBooks(received);
            return;
        }

        BookRepository.loadUserBooks(new BookRepository.Callback() {
            @Override
            public void onLoaded(List<Book> books) {
                showBooks(books);
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(BookshelfActivity.this, "Your books couldn't be loaded.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showBooks(List<Book> books) {
        shelvesContainer.removeAllViews();

        if (books.isEmpty()) {
            addShelf(new ArrayList<>());
            Toast.makeText(this, "You haven't added any books yet.", Toast.LENGTH_SHORT).show();
            return;
        }

        for (int i = 0; i < books.size(); i += BOOKS_PER_SHELF) {
            int end = Math.min(i + BOOKS_PER_SHELF, books.size());
            addShelf(books.subList(i, end));
        }
    }

    private void addShelf(List<Book> booksInShelf) {
        float d = getResources().getDisplayMetrics().density;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < BOOKS_PER_SHELF; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (150 * d), 1f);
            lp.setMargins((int) (6 * d), 0, (int) (6 * d), 0);

            if (i < booksInShelf.size()) {
                Book book = booksInShelf.get(i);

                ImageView cover = new ImageView(this);
                cover.setLayoutParams(lp);
                cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                cover.setBackgroundResource(R.drawable.book_background);
                cover.setContentDescription(book.getTitle());
                ImageHelper.load(book.getCoverUrl(), cover);

                cover.setOnClickListener(v -> showBookDialog(book)); // NUEVO: al tocar la portada

                row.addView(cover);
            } else {
                View empty = new View(this);
                empty.setLayoutParams(lp);
                empty.setVisibility(View.INVISIBLE);
                row.addView(empty);
            }
        }

        shelvesContainer.addView(row);

        View plank = new View(this);
        plank.setBackgroundResource(R.drawable.shelf);
        LinearLayout.LayoutParams plankParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (14 * d));
        plankParams.bottomMargin = (int) (28 * d);
        plank.setLayoutParams(plankParams);

        shelvesContainer.addView(plank);
    }

    private void showBookDialog(Book book) {
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(pad, pad, pad, 0);

        ImageView cover = new ImageView(this);
        cover.setLayoutParams(new LinearLayout.LayoutParams((int) (120 * d), (int) (175 * d)));
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundResource(R.drawable.book_background);
        ImageHelper.load(book.getCoverUrl(), cover);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(book.getTitle());
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setPadding(0, (int) (12 * d), 0, 0);

        TextView tvAuthor = new TextView(this);
        tvAuthor.setText(book.getAuthor().isEmpty() ? "Unknown author" : book.getAuthor());
        tvAuthor.setTextSize(14);
        tvAuthor.setGravity(Gravity.CENTER);

        TextView tvProgress = new TextView(this);
        tvProgress.setText("Progress: " + book.getProgress() + "%");
        tvProgress.setTextSize(14);
        tvProgress.setPadding(0, (int) (16 * d), 0, (int) (4 * d));

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(book.getProgress());
        bar.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50")));
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (10 * d)));

        RatingBar rating = new RatingBar(this, null, android.R.attr.ratingBarStyleSmall);
        rating.setIsIndicator(true);
        rating.setNumStars(5);
        rating.setStepSize(0.5f);
        rating.setRating(book.getRating());
        rating.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#FFC107")));
        LinearLayout.LayoutParams ratingParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ratingParams.topMargin = (int) (12 * d);
        rating.setLayoutParams(ratingParams);

        layout.addView(cover);
        layout.addView(tvTitle);
        layout.addView(tvAuthor);
        layout.addView(tvProgress);
        layout.addView(bar);
        layout.addView(rating);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setView(layout)
                .setNegativeButton("Close", null);

        if (book.getProgress() >= 100) {
            TextView tvDone = new TextView(this);
            tvDone.setText("Finished ✓");
            tvDone.setTextSize(16);
            tvDone.setTypeface(null, Typeface.BOLD);
            tvDone.setTextColor(Color.parseColor("#2E7D32"));
            tvDone.setGravity(Gravity.CENTER);
            tvDone.setPadding(0, (int) (16 * d), 0, 0);
            layout.addView(tvDone);
        } else {
            builder.setPositiveButton("Mark as finished", (dialog, which) ->
                    BookRepository.markFinished(book,
                            () -> {
                                book.setProgress(100);
                                Toast.makeText(this, "Marked as finished: " + book.getTitle(), Toast.LENGTH_SHORT).show();
                            },
                            () -> Toast.makeText(this, "The book couldn't be updated.", Toast.LENGTH_SHORT).show()));
        }

        builder.show();
    }
}