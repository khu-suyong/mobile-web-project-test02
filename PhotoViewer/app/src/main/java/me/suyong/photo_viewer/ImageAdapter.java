package me.suyong.photo_viewer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {
    private List<Pair<Integer, Bitmap>> imageList;
    private Activity activity;

    public ImageAdapter(Activity activity, List<Pair<Integer, Bitmap>> imageList) {
        this.activity = activity;
        this.imageList = imageList;
    }

    @Override
    public ImageViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_image, parent, false);

        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ImageViewHolder holder, int position) {
        Pair<Integer, Bitmap> pair = imageList.get(position);
        holder.imageView.setImageBitmap(pair.second);
        holder.imageView.setOnClickListener((view) -> {
            Intent intent = new Intent(activity, PostViewActivity.class);
            intent.putExtra("id", pair.first);
            activity.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return imageList.size();
    }

    public static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public ImageViewHolder(View itemView) {
            super(itemView);

            imageView = itemView.findViewById(R.id.imageViewItem);
        }
    }
}
