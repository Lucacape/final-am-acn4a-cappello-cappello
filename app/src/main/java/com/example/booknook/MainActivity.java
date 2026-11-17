package com.example.booknook;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import java.util.Calendar;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.content.Intent;
import android.widget.ImageButton;


import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Icons {

    private LinearLayout containerBooks;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<Book> books = new ArrayList<>();
    private TextView tvBookCount;
    private int totalBooks = 0;
    private LinearLayout containerPopular;
    private LinearLayout containerNew;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String currentQuery = "";



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setupBottomBar();

        findViewById(R.id.booksButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, BookshelfActivity.class);
            intent.putExtra("books", new ArrayList<>(books));
            startActivity(intent);
        });

        EditText etFilter = findViewById(R.id.etFilter);
        etFilter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterBooks(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });


        containerBooks = findViewById(R.id.containerBooks);

        containerPopular = findViewById(R.id.containerPopular);
        containerNew = findViewById(R.id.containerReleases);


        loadShelf("https://openlibrary.org/trending/weekly.json?limit=30",
                "works", containerPopular);

        int year = Calendar.getInstance().get(Calendar.YEAR);
        loadShelf("https://openlibrary.org/search.json?q=first_publish_year:" + year
                + "&sort=new&limit=100&fields=key,title,author_name,cover_i", "docs", containerNew);

        LinearLayout rootLayout = findViewById(R.id.rootLayout);

        tvBookCount = new TextView(this);
        tvBookCount.setText("Total: 0 Books");
        tvBookCount.setTextColor(0xFFFFF8E7);
        tvBookCount.setTextSize(16);
        tvBookCount.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.bottomMargin = 16;
        tvBookCount.setLayoutParams(params);

        rootLayout.addView(tvBookCount, 1);

        Button btnAddBook = findViewById(R.id.btnAddBook);
        btnAddBook.setOnClickListener(view -> showSearchBookDialog());

    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserBooks();
    }


    private void showSearchBookDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_search, null);

        EditText etQuery = dialogView.findViewById(R.id.etSearchQuery);
        Button btnSearch = dialogView.findViewById(R.id.btnSearch);
        ProgressBar progress = dialogView.findViewById(R.id.progressSearch);
        ListView lvResults = dialogView.findViewById(R.id.lvResults);

        List<Book> searchResults = new ArrayList<>();
        SearchAdapter adapter = new SearchAdapter(this, searchResults);
        lvResults.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Find Books")
                .setView(dialogView)
                .setNegativeButton("Close", null)
                .create();

        btnSearch.setOnClickListener(view -> {
            String query = etQuery.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "Write something to find...", Toast.LENGTH_SHORT).show();
                return;
            }
            progress.setVisibility(View.VISIBLE);
            searchBooks(query, searchResults, adapter, progress, lvResults);
        });

        lvResults.setOnItemClickListener((parent, view, position, id) -> {
            Book selected = searchResults.get(position);
            books.add(selected);
            addBookCard(selected);
            saveBook(selected);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void searchBooks(String query, List<Book> searchResults, SearchAdapter adapter, ProgressBar progress, ListView lvResults) {
        executor.execute(() -> {
            try {
                String encodedQuery = URLEncoder.encode(query, "UTF-8");
                String urlStr = "https://openlibrary.org/search.json?q=" + encodedQuery
                        + "&limit=15&fields=title,author_name,cover_i";

                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "MiBiblioteca/1.0");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);

                int code = conn.getResponseCode();
                Log.d("BOOKS", "HTTP code: " + code);

                if (code != 200) {
                    runOnUiThread(() -> {
                        progress.setVisibility(View.GONE);
                        Toast.makeText(this, "La API respondió con error " + code, Toast.LENGTH_LONG).show();
                    });
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                JSONArray docs = json.optJSONArray("docs");

                List<Book> newResults = new ArrayList<>();

                if (docs != null) {
                    for (int i = 0; i < docs.length(); i++) {
                        JSONObject doc = docs.getJSONObject(i);

                        String title = doc.optString("title", "No title");

                        String author = "";
                        JSONArray authors = doc.optJSONArray("author_name");
                        if (authors != null && authors.length() > 0) {
                            author = authors.getString(0);
                        }

                        String coverUrl = "";
                        int coverId = doc.optInt("cover_i", -1);
                        if (coverId != -1) {
                            coverUrl = "https://covers.openlibrary.org/b/id/" + coverId + "-M.jpg";
                        }

                        Book book = new Book(title, author);
                        book.setCoverUrl(coverUrl);
                        newResults.add(book);
                    }
                }

                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    searchResults.clear();
                    searchResults.addAll(newResults);
                    adapter.notifyDataSetChanged();

                    lvResults.setVisibility(newResults.isEmpty() ? View.GONE : View.VISIBLE);

                    if (newResults.isEmpty()) {
                        Toast.makeText(this, R.string.no_results, Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                Log.e("BOOKS", "Search failed", e);
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Error while searching: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void addBookCard(Book book) {
        View card = LayoutInflater.from(this).inflate(R.layout.book_card, containerBooks, false);

        TextView tvTitle = card.findViewById(R.id.tvBookTitle);
        TextView tvAuthor = card.findViewById(R.id.tvBookAuthor);
        RatingBar rbRating = card.findViewById(R.id.rbBookRating);
        ImageView ivCover = card.findViewById(R.id.ivBookCover);
        SeekBar sbProgress = card.findViewById(R.id.sbProgress);
        TextView tvProgress = card.findViewById(R.id.tvProgress);

        tvTitle.setText(book.getTitle());
        tvAuthor.setText(book.getAuthor().isEmpty() ? getString(R.string.unknown_author) : book.getAuthor());
        rbRating.setRating(book.getRating());
        sbProgress.setProgress(book.getProgress());
        tvProgress.setText(book.getProgress() + "%");

        rbRating.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
            if (fromUser) {
                book.setRating(rating);
                saveBook(book);
            }
        });

        sbProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (fromUser) {
                    book.setProgress(value);
                    tvProgress.setText(value + "%");
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                saveBook(book);
            }
        });

        card.setTag(book);
        card.setVisibility(book.matches(currentQuery) ? View.VISIBLE : View.GONE);

        containerBooks.addView(card);

        if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
            Glide.with(this)
                    .load(book.getCoverUrl())
                    .centerCrop()
                    .into(ivCover);
        }

        totalBooks++;
        tvBookCount.setText("Total: " + totalBooks + " books");
    }

    private void loadShelf(String urlStr, String arrayKey, LinearLayout container) {
        executor.execute(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "MiBiblioteca/1.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                int code = conn.getResponseCode();
                Log.d("BOOKS", "Repisa HTTP code: " + code);

                if (code != 200) {
                    runOnUiThread(() ->
                            Toast.makeText(this, "The books could not be loaded (" + code + ")", Toast.LENGTH_SHORT).show());
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                JSONArray items = json.optJSONArray(arrayKey);

                List<Book> shelf = new ArrayList<>();

                if (items != null) {
                    for (int i = 0; i < items.length(); i++) {
                        if (shelf.size() >= 20) {
                            break;
                        }

                        JSONObject item = items.getJSONObject(i);

                        int coverId = item.optInt("cover_i", -1);
                        if (coverId == -1) {
                            continue;
                        }

                        String title = item.optString("title", "No Title");

                        String author = "";
                        JSONArray authors = item.optJSONArray("author_name");
                        if (authors != null && authors.length() > 0) {
                            author = authors.getString(0);
                        }

                        Book book = new Book(title, author);
                        book.setCoverUrl("https://covers.openlibrary.org/b/id/" + coverId + "-M.jpg");
                        book.setWorkKey(item.optString("key", ""));
                        shelf.add(book);
                    }
                }

                runOnUiThread(() -> {
                    if (shelf.isEmpty()) {
                        Toast.makeText(this, "There are no books to display on this shelf.\n", Toast.LENGTH_SHORT).show();
                    }
                    for (Book b : shelf) {
                        addShelfCover(b, container);
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(this, "Error loading a shelf", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void addShelfCover(Book book, LinearLayout container) {
        float d = getResources().getDisplayMetrics().density;

        ImageView cover = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (90 * d), (int) (130 * d));
        lp.setMarginEnd((int) (10 * d));
        cover.setLayoutParams(lp);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundResource(R.drawable.book_background);
        cover.setContentDescription(book.getTitle());

        cover.setOnClickListener(v -> showPopularBookDialog(book));

        container.addView(cover);

        Glide.with(this)
                .load(book.getCoverUrl())
                .centerCrop()
                .into(cover);
    }

    private void showPopularBookDialog(Book book) {
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(pad, pad, pad, 0);


        ImageView cover = new ImageView(this);
        cover.setLayoutParams(new LinearLayout.LayoutParams((int) (110 * d), (int) (160 * d)));
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundResource(R.drawable.book_background);
        Glide.with(this)
                .load(book.getCoverUrl())
                .centerCrop()
                .into(cover);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(book.getTitle());
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setPadding(0, (int) (12 * d), 0, 0);

        TextView tvAuthor = new TextView(this);
        tvAuthor.setText(book.getAuthor().isEmpty() ? "Unknown author" : book.getAuthor());
        tvAuthor.setTextSize(14);
        tvAuthor.setGravity(Gravity.CENTER);
        tvAuthor.setPadding(0, (int) (4 * d), 0, 0);


        TextView tvSynopsis = new TextView(this);
        tvSynopsis.setText("Loading synopsis...");
        tvSynopsis.setTextSize(13);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (110 * d));
        scrollParams.topMargin = (int) (12 * d);
        scroll.setLayoutParams(scrollParams);
        scroll.addView(tvSynopsis);

        layout.addView(cover);
        layout.addView(tvTitle);
        layout.addView(tvAuthor);
        layout.addView(scroll);

        fetchSynopsis(book.getWorkKey(), tvSynopsis);

        new AlertDialog.Builder(this)
                .setView(layout)
                .setPositiveButton("Add to Reading", (dialog, which) -> {
                    Book copy = new Book(book.getTitle(), book.getAuthor());
                    copy.setCoverUrl(book.getCoverUrl());
                    books.add(copy);
                    addBookCard(copy);
                    saveBook(copy);
                    Toast.makeText(this, "Added: " + book.getTitle(), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void fetchSynopsis(String workKey, TextView target) {
        if (workKey == null || workKey.isEmpty()) {
            target.setText("No synopsis available.");
            return;
        }

        executor.execute(() -> {
            String result = "No synopsis available.";
            try {
                URL url = new URL("https://openlibrary.org" + workKey + ".json");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "MiBiblioteca/1.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();

                    JSONObject json = new JSONObject(sb.toString());

                    String desc = "";
                    Object d = json.opt("description");
                    if (d instanceof String) {
                        desc = (String) d;
                    } else if (d instanceof JSONObject) {
                        desc = ((JSONObject) d).optString("value", "");
                    }

                    desc = desc.split("\n-{5,}")[0].trim();

                    if (!desc.isEmpty()) {
                        result = desc;
                    }
                }
                conn.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
                result = "The synopsis could not be loaded.";
            }

            String finalResult = result;
            runOnUiThread(() -> target.setText(finalResult));
        });
    }


    private String bookDocId(Book book) {
        return String.valueOf((book.getTitle() + "|" + book.getAuthor()).hashCode());
    }


    private void saveBook(Book book) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("title", book.getTitle());
        data.put("author", book.getAuthor());
        data.put("coverUrl", book.getCoverUrl());
        data.put("rating", (double) book.getRating());
        data.put("progress", book.getProgress());

        db.collection("users").document(user.getUid())
                .collection("books").document(bookDocId(book))
                .set(data)
                .addOnFailureListener(e ->
                        Toast.makeText(this, "The book couldn't be saved.", Toast.LENGTH_SHORT).show());
    }


    private void loadUserBooks() {
        FirebaseUser user = auth.getCurrentUser();


        if (user == null) {
            clearBooks();
            return;
        }

        db.collection("users").document(user.getUid())
                .collection("books").get()
                .addOnSuccessListener(snapshot -> {
                    clearBooks();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String title = doc.getString("title");
                        String author = doc.getString("author");

                        Book book = new Book(title != null ? title : "No title",
                                author != null ? author : "");
                        book.setCoverUrl(doc.getString("coverUrl"));

                        Double rating = doc.getDouble("rating");
                        Long progress = doc.getLong("progress");
                        if (rating != null) book.setRating(rating.floatValue());
                        if (progress != null) book.setProgress(progress.intValue());

                        books.add(book);

                        if (book.getProgress() < 100) {
                            addBookCard(book);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Your books couldn't be loaded.", Toast.LENGTH_SHORT).show());
    }


    private void clearBooks() {
        containerBooks.removeAllViews();
        books.clear();
        totalBooks = 0;
        tvBookCount.setText("Total: 0 books");
    }

    private void filterBooks(String query) {
        currentQuery = query;

        for (int i = 0; i < containerBooks.getChildCount(); i++) {
            View card = containerBooks.getChildAt(i);
            Book book = (Book) card.getTag();

            if (book != null) {
                card.setVisibility(book.matches(query) ? View.VISIBLE : View.GONE);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}