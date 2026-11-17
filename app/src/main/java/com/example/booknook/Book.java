package com.example.booknook;

import java.io.Serializable;

public class Book implements Serializable {
    private String title;
    private String author;
    private float rating;
    private String coverUrl;
    private int progress;
    private String workKey;


    public Book(String title, String author) {
        this.title = title;
        this.author = author;
        this.rating = 0f;
        this.coverUrl = null;
        this.progress = 0;
        this.workKey = "";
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

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public String getWorkKey() { return workKey; }

    public void setWorkKey(String workKey) { this.workKey = workKey; }
}



