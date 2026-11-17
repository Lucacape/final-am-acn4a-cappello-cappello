package com.example.booknook;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class BookRepository {

    public interface Callback {
        void onLoaded(List<Book> books);
        void onError(Exception e);
    }


    public static String docId(Book book) {
        return String.valueOf((book.getTitle() + "|" + book.getAuthor()).hashCode());
    }

    public static void updateBook(Book book, int progress, float rating, Runnable onSuccess, Runnable onFailure) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            onFailure.run();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("books").document(docId(book))
                .update("progress", progress, "rating", (double) rating)
                .addOnSuccessListener(unused -> onSuccess.run())
                .addOnFailureListener(e -> onFailure.run());
    }


    public static void deleteBook(Book book, Runnable onSuccess, Runnable onFailure) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            onFailure.run();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("books").document(docId(book))
                .delete()
                .addOnSuccessListener(unused -> onSuccess.run())
                .addOnFailureListener(e -> onFailure.run());
    }


    public static void loadUserBooks(Callback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            callback.onLoaded(new ArrayList<>());
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("books").get()
                .addOnSuccessListener(snapshot -> {
                    List<Book> list = new ArrayList<>();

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

                        list.add(book);
                    }

                    callback.onLoaded(list);
                })
                .addOnFailureListener(callback::onError);
    }
}

