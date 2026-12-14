package com.harbi.tv.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.harbi.tv.R;
import com.harbi.tv.models.MediaItem;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.ViewHolder> {
    private final List<MediaItem> items;
    private final OnMediaListener listener;

    public interface OnMediaListener {
        void onMediaFocused(MediaItem item);
        void onMediaClicked(MediaItem item);
    }

    public MediaAdapter(List<MediaItem> items, OnMediaListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_poster, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MediaItem item = items.get(position);
        holder.title.setText(item.title);
        holder.rating.setText(String.format("★ %.1f", item.rating));

        Glide.with(holder.poster.getContext())
                .load(item.getFullPosterUrl())
                .placeholder(R.mipmap.ic_launcher)
                .error(R.mipmap.ic_launcher)
                .centerCrop()
                .into(holder.poster);

        holder.itemView.setOnFocusChangeListener((v, hasFocus) -> {
            v.animate().scaleX(hasFocus ? 1.08f : 1.0f).scaleY(hasFocus ? 1.08f : 1.0f).setDuration(150).start();
            if (hasFocus && listener != null) {
                listener.onMediaFocused(item);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMediaClicked(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView poster;
        TextView title, rating;

        ViewHolder(View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.img_poster);
            title = itemView.findViewById(R.id.txt_title);
            rating = itemView.findViewById(R.id.txt_rating);
        }
    }
}
