package com.example.booknook;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.RatingBar;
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



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        containerBooks = findViewById(R.id.containerBooks);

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
                .setTitle("Buscar libro")
                .setView(dialogView)
                .setNegativeButton("Cerrar", null)
                .create();

        btnSearch.setOnClickListener(v -> {
            String query = etQuery.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "Escribí algo para buscar", Toast.LENGTH_SHORT).show();
                return;
            }
            progress.setVisibility(View.VISIBLE);
            searchBooks(query, searchResults, adapter, progress);
        });

        lvResults.setOnItemClickListener((parent, view, position, id) -> {
            Book selected = searchResults.get(position);
            books.add(selected);
            addBookCard(selected);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void searchBooks(String query, List<Book> searchResults, SearchAdapter adapter, ProgressBar progress) {
        executor.execute(() -> {
            try {
                String encodedQuery = URLEncoder.encode(query, "UTF-8");
                String urlStr = "https://www.googleapis.com/books/v1/volumes?q=" + encodedQuery + "&maxResults=15";

                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                JSONArray items = json.optJSONArray("items");

                List<Book> newResults = new ArrayList<>();

                if (items != null) {
                    for (int i = 0; i < items.length(); i++) {
                        JSONObject volumeInfo = items.getJSONObject(i).getJSONObject("volumeInfo");

                        String title = volumeInfo.optString("title", "Sin título");

                        String author = "";
                        JSONArray authors = volumeInfo.optJSONArray("authors");
                        if (authors != null && authors.length() > 0) {
                            author = authors.getString(0);
                        }

                        String coverUrl = "";
                        JSONObject imageLinks = volumeInfo.optJSONObject("imageLinks");
                        if (imageLinks != null) {
                            coverUrl = imageLinks.optString("thumbnail", "");
                            coverUrl = coverUrl.replace("http://", "https://");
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

                    if (newResults.isEmpty()) {
                        Toast.makeText(this, "No se encontraron resultados", Toast.LENGTH_SHORT).show();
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

        tvTitle.setText(book.getTitle());
        tvAuthor.setText(book.getAuthor().isEmpty() ? "Autor desconocido" : book.getAuthor());
        rbRating.setRating(book.getRating());

        rbRating.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
            if (fromUser) {
                book.setRating(rating);
            }
        });

        containerBooks.addView(card);

        if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
            Glide.with(this)
                    .load(book.getCoverUrl())
                    .centerCrop()
                    .into(ivCover);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}