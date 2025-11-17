package me.suyong.photo_viewer;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PostViewActivity extends AppCompatActivity {
    final String site_url = "https://suyong.pythonanywhere.com"; // http://10.0.2.2:8000";

    TextView title;
    TextView text;
    ImageView image;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_post_view);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        title = findViewById(R.id.title);
        text = findViewById(R.id.text);
        image = findViewById(R.id.image);

        Intent intent = getIntent();
        int id = intent.getIntExtra("id", 0);
        FetchPostData fetch = new FetchPostData(site_url + "/api_root/Post/");
        fetch.execute(id);
    }

    private class PostData {
        public String title = "";
        public String text = "";
        public Date createdAt = new Date();
        public Date publishedAt = new Date();
        public String imageUrl = null;

        @NonNull
        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder();
            builder.append("{").append("\n");
            builder.append("  \"title\": \"").append(this.title).append("\"").append("\n");
            builder.append("  \"text\": \"").append(this.text).append("\"").append("\n");
            builder.append("  \"createdAt\": \"").append(this.createdAt.toString()).append("\"").append("\n");
            builder.append("  \"publishedAt\": \"").append(this.publishedAt.toString()).append("\"").append("\n");
            builder.append("  \"imageUrl\": \"").append(this.imageUrl).append("\"").append("\n");
            builder.append("}");

            return builder.toString();
        }
    }

    private class FetchPostData extends AsyncTask<Integer, Integer, PostData> {
        private String apiUrl;

        public FetchPostData(String url) {
            this.apiUrl = url;
        }

        @Override
        protected PostData doInBackground(Integer... ids) {
            PostData result = new PostData();

            try {
                Integer id = ids[0];
                String url = this.apiUrl + id;
                Log.d("url", url);
                String token = "c7ab80a3f4c233f457804188c7c8821d6ba34a64";
                URL urlAPI = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) urlAPI.openConnection();
                conn.setRequestProperty("Authorization", "Token " + token);
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    InputStream is = conn.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                    StringBuilder response = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    is.close();
                    String strJson = response.toString();
                    JSONObject json = new JSONObject(strJson);

                    result.title = json.getString("title");
                    result.text = json.getString("text");
                    result.imageUrl = json.getString("image");

                    SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.KOREAN);
                    result.createdAt = formatter.parse(json.getString("created_date"));
                    result.publishedAt = formatter.parse(json.getString("published_date"));
                } else {
                    InputStream is = conn.getErrorStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                    StringBuilder errorResult = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorResult.append(line);
                    }

                    Log.d("error", errorResult.toString());
                    is.close();
                }

            } catch (IOException | JSONException | ParseException e) {
                e.printStackTrace();
            }

            return result;
        }

        @Override
        protected void onPostExecute(PostData data) {
            Log.d("fetchPostData", data.toString());

            title.setText(data.title);
            text.setText(data.text);

            if (data.imageUrl != null) {
                new Thread(() -> {
                    try {
                        URL url = new URL(data.imageUrl);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        InputStream imgStream = conn.getInputStream();

                        Bitmap bitmap = BitmapFactory.decodeStream(imgStream);
                        runOnUiThread(() -> {
                            image.setImageBitmap(bitmap);
                        });
                        imgStream.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }).start();
            }
        }
    }
}