package com.example.booknook;

public class Book {
    private String title;
    private String author;
    private float rating;
    private String coverUrl;


    public Book(String title, String author) {
        this.title = title;
        this.author = author;
        this.rating = 0f;
        this.coverUrl = null;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getCoverUrl() {
        return coverUrl;
    }
}
