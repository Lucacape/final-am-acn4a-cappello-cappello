package com.example.booknook;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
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

public class MainActivity extends AppCompatActivity {

    private LinearLayout containerBooks;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<Book> books = new ArrayList<>();
    private TextView tvBookCount;
    private int totalBooks = 0;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        containerBooks = findViewById(R.id.containerBooks);

        LinearLayout rootLayout = findViewById(R.id.rootLayout);

        tvBookCount = new TextView(this);
        tvBookCount.setText("Total: 0 libros");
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
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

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
                e.printStackTrace();
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Error al buscar. Revisá tu conexión.", Toast.LENGTH_SHORT).show();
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
            }
        });

        containerBooks.addView(card);

        if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
            Glide.with(this)
                    .load(book.getCoverUrl())
                    .centerCrop()
                    .into(ivCover);
        }

        totalBooks++;
        tvBookCount.setText("Total: " + totalBooks + " libros");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}