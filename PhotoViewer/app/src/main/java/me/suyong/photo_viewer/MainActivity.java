package me.suyong.photo_viewer;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private ActivityResultLauncher<Intent> pickImageLauncher;
    private Consumer<Uri> callback;
    private static final int MY_PERMISSIONS_REQUEST_WRITE_EXTERNAL_STORAGE = 1;

    ImageView imgView;
    TextView textView;
    String site_url = "https://suyong.pythonanywhere.com"; // "http://10.0.2.2:8000";
    JSONObject post_json;
    String imageUrl = null;
    Bitmap bmImg = null;

    CloudImage taskDownload;
     PutPost taskUpload;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

//        imgView = (ImageView) findViewById(R.id.imgView);
        textView = (TextView) findViewById(R.id.textView);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        if (callback != null) {
                            Uri uri = result.getData().getData();
                            callback.accept(uri);
                            callback = null;
                        }
                    }
                }
        );
    }

    public void onClickDownload(View v) {
        if (taskDownload != null && taskDownload.getStatus() == AsyncTask.Status.RUNNING) {
            taskDownload.cancel(true);
        }

        taskDownload = new CloudImage(this);
        taskDownload.execute(site_url + "/api_root/Post/");
        Toast.makeText(getApplicationContext(), "Download", Toast.LENGTH_LONG).show();
    }

    public void onClickUpload(View v) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("새로운 이미지 게시");

        View view = LayoutInflater.from(getApplicationContext()).inflate(R.layout.upload_form, null, false);
        EditText title = (EditText) view.findViewById(R.id.title);
        EditText content = (EditText) view.findViewById(R.id.content);
        Button imageUpload = (Button) view.findViewById(R.id.image_upload);
        ImageView imageView = (ImageView) view.findViewById(R.id.image);

        imageUpload.setOnClickListener((View btn) -> {
            callback = imageView::setImageURI;
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            pickImageLauncher.launch(intent);
        });

        builder.setView(view);
        builder.setPositiveButton("업로드", (dialog, which) -> {
            Drawable drawable = imageView.getDrawable();
            if (!(drawable instanceof BitmapDrawable)) {
                Toast.makeText(getApplicationContext(), "업로드할 이미지가 없습니다", Toast.LENGTH_LONG).show();
                return;
            }
            Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();

            UploadData data = new UploadData(
                    title.getText().toString(),
                    content.getText().toString(),
                    bitmap
            );

            if (taskUpload != null && taskUpload.getStatus() == AsyncTask.Status.RUNNING) {
                taskUpload.cancel(true);
            }

            taskUpload = new PutPost(site_url + "/api_root/Post/");
            taskUpload.execute(data);
            Toast.makeText(getApplicationContext(), "Upload", Toast.LENGTH_LONG).show();
        });
        builder.setNegativeButton("취소", (dialog, which) -> {
            dialog.dismiss();
        });

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private class UploadData {
        public String title;
        public String content;
        public Bitmap image;

        public UploadData(
                String title,
                String content,
                Bitmap image
        ) {
            this.title = title;
            this.content = content;
            this.image = image;
        }
    }

    private class PutPost extends AsyncTask<UploadData, Boolean, Boolean> {
        private String apiUrl;

        public PutPost(String url) {
            this.apiUrl = url;
        }

        @Override
        protected Boolean doInBackground(UploadData... dataset) {
            try {
                UploadData data = dataset[0];
                String token = "c7ab80a3f4c233f457804188c7c8821d6ba34a64";
                URL urlAPI = new URL(apiUrl);
                HttpURLConnection conn = (HttpURLConnection) urlAPI.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);
                conn.setDoInput(true);
                conn.setDoOutput(true);
                conn.setUseCaches(false);

                final String boundary = "----boundary" + System.currentTimeMillis();
                final String LF = "\r\n";
                conn.setRequestProperty("Authorization", "Token " + token);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                DataOutputStream out = new DataOutputStream(conn.getOutputStream());
                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"author\"" + LF);
                out.writeBytes("Content-Type: text/plain; charset=UTF-8" + LF);
                out.writeBytes(LF);
                out.writeBytes("1" + LF); // TODO: author 변경 기능

                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"title\"" + LF);
                out.writeBytes("Content-Type: text/plain; charset=UTF-8" + LF);
                out.writeBytes(LF);
                out.writeBytes(data.title + LF);

                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"text\"" + LF);
                out.writeBytes("Content-Type: text/plain; charset=UTF-8" + LF);
                out.writeBytes(LF);
                out.writeBytes(data.content + LF);

                java.text.SimpleDateFormat formatter =
                        new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.KOREAN);
                formatter.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                String time = formatter.format(new java.util.Date());
                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"created_date\"" + LF);
                out.writeBytes("Content-Type: text/plain; charset=UTF-8" + LF);
                out.writeBytes(LF);
                out.writeBytes(time + LF);

                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"published_date\"" + LF);
                out.writeBytes("Content-Type: text/plain; charset=UTF-8" + LF);
                out.writeBytes(LF);
                out.writeBytes(time + LF);

                out.writeBytes("--" + boundary + LF);
                out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"android_image.png\"" + LF);
                out.writeBytes("Content-Type: image/png" + LF);
                out.writeBytes(LF);
                ByteArrayOutputStream os = new ByteArrayOutputStream();
                data.image.compress(Bitmap.CompressFormat.PNG, 100, os);
                out.write(os.toByteArray());
                out.writeBytes(LF);

                // END
                out.writeBytes("--" + boundary + "--" + LF);
                out.flush();
                out.close();

                int responseCode = conn.getResponseCode();
                if (responseCode < 300 && responseCode >= 200) {
                    return true;
                } else {
                    InputStream is = conn.getErrorStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                    StringBuilder result = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }

                    Log.d("response", result.toString());
                    is.close();
                }

            } catch (IOException e) {
                e.printStackTrace();
            }

            return false;
        }

        @Override
        protected void onPostExecute(Boolean isSuccess) {
            if (isSuccess) {

                Toast.makeText(getApplicationContext(), "업로드 성공!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getApplicationContext(), "업로드 실패!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private class CloudImage extends AsyncTask<String, Integer, List<Pair<Integer, Bitmap>>> {
        private Activity activity;

        public CloudImage(Activity activity) {
            this.activity = activity;
        }

        @Override
        protected List<Pair<Integer, Bitmap>> doInBackground(String... urls) {
            List<Pair<Integer, Bitmap>> bitmapList = new ArrayList<>();

            try {
                String apiUrl = urls[0];
                String token = "c7ab80a3f4c233f457804188c7c8821d6ba34a64";
                URL urlAPI = new URL(apiUrl);
                HttpURLConnection conn = (HttpURLConnection) urlAPI.openConnection();
                conn.setRequestProperty("Authorization", "Token " + token);
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    InputStream is = conn.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                    StringBuilder result = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }

                    is.close();
                    String strJson = result.toString();
                    JSONArray aryJson = new JSONArray(strJson);

                    for (int i = 0; i < aryJson.length(); i++) {
                        post_json = (JSONObject) aryJson.get(i);
                        imageUrl = post_json.getString("image");

                        if (!imageUrl.equals("")) {
                            URL myImageURL = new URL(imageUrl);
                            conn = (HttpURLConnection) myImageURL.openConnection();
                            InputStream imgStream = conn.getInputStream();

                            Bitmap imageBitmap = BitmapFactory.decodeStream(imgStream);
                            bitmapList.add(new Pair<>(i + 1, imageBitmap));
                            imgStream.close();
                        }
                    }
                }

            } catch (IOException | JSONException e) {
                e.printStackTrace();
            }

            return bitmapList;
        }

        @Override
        protected void onPostExecute(List<Pair<Integer, Bitmap>> pairs) {
            if (pairs.isEmpty()) {
                textView.setText("불러올 이미지가 없습니다.");
            } else {
                textView.setText("이미지 로드 성공!");

                RecyclerView recyclerView = findViewById(R.id.recyclerView);
                ImageAdapter adapter = new ImageAdapter(activity, pairs);
                recyclerView.setLayoutManager(new LinearLayoutManager(MainActivity.this));
                recyclerView.setAdapter(adapter);
            }
        }
    }
}