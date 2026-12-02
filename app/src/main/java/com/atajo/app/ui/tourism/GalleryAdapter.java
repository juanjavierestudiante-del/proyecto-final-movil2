package com.atajo.app.ui.tourism;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.atajo.app.R;
import com.atajo.app.data.images.RemoteImageLoader;
import com.atajo.app.models.TourismPhoto;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de la galería. GRID para la pantalla completa y COMPACT para la
 * vista previa de la ficha turística.
 */
public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.Holder> {

    public enum Mode {
        GRID,
        COMPACT
    }

    public interface Listener {
        void onPhotoClick(TourismPhoto photo);
    }

    public interface UserNameResolver {
        String resolve(String userId);
    }

    private final Mode mode;
    private final Listener listener;
    private final UserNameResolver userNameResolver;
    private final List<TourismPhoto> photos = new ArrayList<>();

    public GalleryAdapter(Mode mode, UserNameResolver userNameResolver, Listener listener) {
        this.mode = mode;
        this.userNameResolver = userNameResolver;
        this.listener = listener;
    }

    public void setPhotos(List<TourismPhoto> newPhotos) {
        photos.clear();
        if (newPhotos != null) {
            photos.addAll(newPhotos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = mode == Mode.GRID
                ? R.layout.item_gallery_photo : R.layout.item_gallery_compact;
        View view = LayoutInflater.from(parent.getContext())
                .inflate(layout, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TourismPhoto photo = photos.get(position);
        holder.bind(photo);
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final ImageView photoView;
        private final TextView badge;
        private final TextView meta;

        Holder(@NonNull View itemView) {
            super(itemView);
            photoView = itemView.findViewById(R.id.iv_photo);
            badge = itemView.findViewById(R.id.tv_badge);
            meta = itemView.findViewById(R.id.tv_meta);
        }

        void bind(TourismPhoto photo) {
            RemoteImageLoader.getInstance(itemView.getContext())
                    .loadThumbnail(photo, photoView);

            boolean official = photo.isOfficial();
            badge.setText(official ? R.string.gallery_official : R.string.gallery_community);
            badge.setBackgroundResource(official
                    ? R.drawable.bg_badge_official : R.drawable.bg_badge_community);
            badge.setTextColor(ContextCompat.getColor(itemView.getContext(),
                    official ? R.color.brand_teal_dark : R.color.brand_coral_dark));

            if (meta != null) {
                meta.setText(buildMeta(photo));
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPhotoClick(photo);
                }
            });
        }

        private String buildMeta(TourismPhoto photo) {
            if (photo.isOfficial()) {
                String author = photo.getAuthor().trim();
                String license = photo.getLicense().trim();
                if (!author.isEmpty() && !license.isEmpty()) {
                    return itemView.getContext().getString(
                            R.string.gallery_photo_attribution, author, license);
                }
                return author.isEmpty() ? "Atajo" : author;
            }
            String user = photo.getUserId();
            if (userNameResolver != null) {
                String resolved = userNameResolver.resolve(user);
                if (resolved != null && !resolved.trim().isEmpty()) {
                    user = resolved;
                }
            }
            String by = itemView.getContext().getString(R.string.gallery_photo_by, user);
            String date = PhotoDateFormatter.format(photo.getCreatedAt());
            return date.isEmpty() ? by : by + " · " + date;
        }
    }
}
