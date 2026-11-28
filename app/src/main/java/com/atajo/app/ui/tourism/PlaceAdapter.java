package com.atajo.app.ui.tourism;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.atajo.app.R;
import com.atajo.app.models.Place;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador reutilizado por los listados de Turismo y por los destacados de Inicio.
 * El layout se elige en el constructor (item_place o item_place_featured).
 */
public class PlaceAdapter extends RecyclerView.Adapter<PlaceAdapter.PlaceViewHolder> {

    public interface OnPlaceClickListener {
        void onPlaceClick(Place place);
    }

    private final int itemLayout;
    private final OnPlaceClickListener listener;
    private final List<Place> places = new ArrayList<>();

    public PlaceAdapter(int itemLayout, List<Place> initialPlaces, OnPlaceClickListener listener) {
        this.itemLayout = itemLayout;
        this.listener = listener;
        this.places.addAll(initialPlaces);
    }

    public void submitList(List<Place> newPlaces) {
        places.clear();
        places.addAll(newPlaces);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(itemLayout, parent, false);
        return new PlaceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {
        holder.bind(places.get(position));
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    class PlaceViewHolder extends RecyclerView.ViewHolder {

        private final ImageView image;
        private final TextView category;
        private final TextView name;
        private final TextView summary;
        private final TextView zone;

        PlaceViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.iv_image);
            category = itemView.findViewById(R.id.tv_category);
            name = itemView.findViewById(R.id.tv_name);
            summary = itemView.findViewById(R.id.tv_summary);
            zone = itemView.findViewById(R.id.tv_zone);
        }

        void bind(Place place) {
            image.setImageResource(place.getImageResId());
            category.setText(PlaceCategories.label(itemView.getContext(), place.getCategory()));
            name.setText(place.getName());
            summary.setText(place.getShortDescription());
            if (zone != null) {
                zone.setText(place.getZone());
            }
            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onPlaceClick(places.get(position));
                }
            });
        }
    }
}
