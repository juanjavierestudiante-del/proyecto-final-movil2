package com.atajo.app.ui.profile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.atajo.app.R;
import com.atajo.app.data.images.RemoteImageLoader;
import com.atajo.app.models.TourismPhoto;
import com.atajo.app.ui.tourism.PhotoDateFormatter;

import java.util.ArrayList;
import java.util.List;

/** Adaptador horizontal de "Mis aportes" en el perfil. */
public class ContributionAdapter extends RecyclerView.Adapter<ContributionAdapter.Holder> {

    public static final class Item {
        private final TourismPhoto photo;
        private final String placeName;

        public Item(TourismPhoto photo, String placeName) {
            this.photo = photo;
            this.placeName = placeName;
        }

        public TourismPhoto getPhoto() {
            return photo;
        }

        public String getPlaceName() {
            return placeName;
        }
    }

    public interface Listener {
        void onContributionClick(Item item);
    }

    private final List<Item> items = new ArrayList<>();
    private final Listener listener;

    public ContributionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Item> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_contribution, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final ImageView photo;
        private final TextView place;
        private final TextView date;

        Holder(@NonNull View itemView) {
            super(itemView);
            photo = itemView.findViewById(R.id.iv_photo);
            place = itemView.findViewById(R.id.tv_place);
            date = itemView.findViewById(R.id.tv_date);
        }

        void bind(Item item) {
            RemoteImageLoader.getInstance(itemView.getContext())
                    .loadThumbnail(item.getPhoto(), photo);
            place.setText(item.getPlaceName());
            date.setText(PhotoDateFormatter.format(item.getPhoto().getCreatedAt()));
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onContributionClick(item);
                }
            });
        }
    }
}
