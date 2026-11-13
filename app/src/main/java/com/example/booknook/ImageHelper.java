package com.example.booknook;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
public class ImageHelper {

    public static final String LOGIN_ICON_URL = "https://img.icons8.com/?size=100&id=zclNwQmYzWed&format=png&color=000000";
    public static final String BACK_ICON_URL = "https://img.icons8.com/?size=100&id=F8uX3yqpGsDC&format=png&color=000000";
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void load(String urlStr, ImageView target) {

        new Thread(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setDoInput(true);
                conn.connect();

                InputStream in = conn.getInputStream();

                Bitmap bitmap = BitmapFactory.decodeStream(in);
                in.close();
                conn.disconnect();


                if (bitmap != null) {
                    mainHandler.post(() -> target.setImageBitmap(bitmap));
                }

            } catch (Exception e) {
                Log.e("ImageHelper", "Error al descargar la imagen", e);
            }
        }).start();
    }


}
