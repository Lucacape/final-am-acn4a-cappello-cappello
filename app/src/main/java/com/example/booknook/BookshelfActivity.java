package com.example.booknook;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class BookshelfActivity extends Icons {

    private static final int BOOKS_PER_SHELF = 3;

    private LinearLayout shelvesContainer;

    private final List<Book> currentBooks = new ArrayList<>();

    private String query = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookshelf);
        setupBottomBar();

        shelvesContainer = findViewById(R.id.shelvesContainer);

        EditText etFilter = findViewById(R.id.etFilter);
        etFilter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                renderShelves();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();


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
        currentBooks.clear();
        currentBooks.addAll(books);

        if (books.isEmpty()) {
            Toast.makeText(this, "You haven't added any books yet.", Toast.LENGTH_SHORT).show();
        }

        renderShelves();
    }


    private void renderShelves() {
        shelvesContainer.removeAllViews();

        List<Book> reading = new ArrayList<>();
        List<Book> finished = new ArrayList<>();

        for (Book book : currentBooks) {
            if (!book.matches(query)) continue;

            if (book.getProgress() >= 100) {
                finished.add(book);
            } else {
                reading.add(book);
            }
        }

        addSectionTitle("Reading");
        addShelves(reading);

        addSectionTitle("Finished");
        addShelves(finished);


    }



    private void addSectionTitle(String text) {
        float d = getResources().getDisplayMetrics().density;

        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(getColor(R.color.cream_text));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, (int) (8 * d), 0, (int) (12 * d));

        shelvesContainer.addView(title);
    }


    private void addShelves(List<Book> list) {
        if (list.isEmpty()) {
            addShelf(new ArrayList<>());
            return;
        }

        for (int i = 0; i < list.size(); i += BOOKS_PER_SHELF) {
            int end = Math.min(i + BOOKS_PER_SHELF, list.size());
            addShelf(list.subList(i, end));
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

                cover.setOnClickListener(v -> showBookDialog(book));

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
        ColorStateList green = ColorStateList.valueOf(Color.parseColor("#4CAF50"));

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

        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(book.getProgress());
        seek.setProgressTintList(green);
        seek.setThumbTintList(green);
        seek.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                tvProgress.setText("Progress: " + value + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        RatingBar rating = new RatingBar(this);
        rating.setNumStars(5);
        rating.setStepSize(0.5f);
        rating.setIsIndicator(false);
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
        layout.addView(seek);
        layout.addView(rating);

        if (book.getProgress() >= 100) {
            TextView tvDone = new TextView(this);
            tvDone.setText("Finished ✓");
            tvDone.setTextSize(16);
            tvDone.setTypeface(null, Typeface.BOLD);
            tvDone.setTextColor(Color.parseColor("#2E7D32"));
            tvDone.setGravity(Gravity.CENTER);
            tvDone.setPadding(0, (int) (12 * d), 0, 0);
            layout.addView(tvDone);
        }


        Button btnDelete = new Button(this);
        btnDelete.setText("Delete book");
        btnDelete.setTextColor(Color.WHITE);
        btnDelete.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#B3261E")));
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        deleteParams.topMargin = (int) (16 * d);
        btnDelete.setLayoutParams(deleteParams);
        layout.addView(btnDelete);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) ->
                        saveChanges(book, seek.getProgress(), rating.getRating()))
                .setNegativeButton("Close", null);

        if (book.getProgress() < 100) {
            builder.setNeutralButton("Mark as finished", (dialog, which) ->
                    saveChanges(book, 100, rating.getRating()));
        }

        AlertDialog dialog = builder.create();


        btnDelete.setOnClickListener(v -> confirmDelete(book, dialog));

        dialog.show();
    }


    private void confirmDelete(Book book, AlertDialog bookDialog) {
        new AlertDialog.Builder(this)
                .setTitle("Delete book")
                .setMessage("Remove \"" + book.getTitle() + "\" from your account? This can't be undone.")
                .setPositiveButton("Delete", (dialog, which) ->
                        BookRepository.deleteBook(book,
                                () -> {
                                    currentBooks.remove(book);
                                    renderShelves();
                                    bookDialog.dismiss();
                                    Toast.makeText(this, "Book deleted.", Toast.LENGTH_SHORT).show();
                                },
                                () -> Toast.makeText(this, "The book couldn't be deleted.", Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveChanges(Book book, int progress, float rating) {
        BookRepository.updateBook(book, progress, rating,
                () -> {
                    book.setProgress(progress);
                    book.setRating(rating);
                    renderShelves();
                    Toast.makeText(this, "Saved: " + book.getTitle(), Toast.LENGTH_SHORT).show();
                },
                () -> Toast.makeText(this, "The book couldn't be updated.", Toast.LENGTH_SHORT).show());
    }
}