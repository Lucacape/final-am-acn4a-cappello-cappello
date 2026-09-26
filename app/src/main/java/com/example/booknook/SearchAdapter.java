package com.example.booknook;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

import java.util.List;
public class SearchAdapter extends ArrayAdapter<Book> {
    public SearchAdapter(Context context, List<Book> results) {
        super(context, 0, results);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.dialog_search_result, parent, false);
        }

        Book book = getItem(position);

        TextView tvTitle = convertView.findViewById(R.id.tvResultTitle);
        TextView tvAuthor = convertView.findViewById(R.id.tvResultAuthor);
        ImageView ivCover = convertView.findViewById(R.id.ivResultCover);

        tvTitle.setText(book.getTitle());
        tvAuthor.setText(book.getAuthor().isEmpty() ? "Autor desconocido" : book.getAuthor());

        if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
            Glide.with(getContext())
                    .load(book.getCoverUrl())
                    .centerCrop()
                    .into(ivCover);
        } else {
            ivCover.setImageDrawable(null);
        }

        return convertView;
    }
}


