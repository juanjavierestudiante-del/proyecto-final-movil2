package com.atajo.app.ui.tourism;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.databinding.FragmentTourismBinding;
import com.atajo.app.maps.MapEngine;
import com.atajo.app.models.Place;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TourismFragment extends Fragment {

    private static final int FIT_PADDING_PX = 80;

    private FragmentTourismBinding binding;
    private PlaceRepository placeRepository;
    private TourismPhotoRepository photoRepository;
    private PlaceAdapter adapter;
    private MapView mapView;
    private final Map<String, Marker> markers = new HashMap<>();
    private List<Place> visiblePlaces = Collections.emptyList();
    private Drawable placeIcon;
    private Drawable selectedIcon;
    private Place selectedPlace;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTourismBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        placeRepository = PlaceRepository.getInstance(requireContext());
        photoRepository = TourismPhotoRepository.getInstance(requireContext());
        binding.cardTourMap.setClipToOutline(true);

        adapter = new PlaceAdapter(R.layout.item_place,
                placeRepository.getAll(),
                place -> navigateToPlace(place.getId()),
                place -> photoRepository.getCoverPhoto(place.getId()));

        binding.rvPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlaces.setAdapter(adapter);

        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            applyFilter(categoryForChip(checkedIds.get(0)));
        });

        binding.btnZoomIn.setOnClickListener(v -> zoom(true));
        binding.btnZoomOut.setOnClickListener(v -> zoom(false));
        binding.btnRecenter.setOnClickListener(v -> {
            hidePlacePanel();
            fitVisiblePlaces();
        });
        binding.btnTourMapClose.setOnClickListener(v -> hidePlacePanel());
        binding.btnTourMapDetail.setOnClickListener(v -> {
            if (selectedPlace != null) {
                navigateToPlace(selectedPlace.getId());
            }
        });

        setUpMap();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding == null) {
            return;
        }
        int checkedChip = binding.chipGroupCategories.getCheckedChipId();
        applyFilter(checkedChip == View.NO_ID ? "all" : categoryForChip(checkedChip));
    }

    private void setUpMap() {
        MapEngine.configure(requireContext());
        mapView = binding.mapView;
        MapEngine.prepare(mapView, requireContext());

        placeIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_place);
        selectedIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_place_selected);

        // Un toque en el mapa (fuera de un marcador) cierra el panel del lugar.
        mapView.getOverlays().add(0, new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                hidePlacePanel();
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        }));

        renderMapMarkers(visiblePlaces.isEmpty()
                ? placeRepository.getAll()
                : visiblePlaces);
    }

    private void applyFilter(String category) {
        List<Place> places = placeRepository.getByCategory(category);
        adapter.submitList(places);
        binding.tvCount.setText(getResources().getQuantityString(
                R.plurals.tour_places_count, places.size(), places.size()));
        binding.tvEmpty.setVisibility(places.isEmpty() ? View.VISIBLE : View.GONE);
        hidePlacePanel();
        renderMapMarkers(places);
    }

    private void renderMapMarkers(List<Place> places) {
        visiblePlaces = new ArrayList<>(places);
        if (mapView == null) {
            return;
        }

        for (Marker marker : markers.values()) {
            mapView.getOverlays().remove(marker);
        }
        markers.clear();

        for (Place place : places) {
            if (!place.hasLocation()) {
                continue;
            }
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(place.getLatitude(), place.getLongitude()));
            marker.setIcon(placeIcon);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle(place.getName());
            marker.setSnippet(place.getShortDescription());
            marker.setRelatedObject(place.getId());
            marker.setOnMarkerClickListener((clicked, map) -> {
                Object related = clicked.getRelatedObject();
                if (!(related instanceof String)) {
                    return false;
                }
                Place place2 = placeRepository.findById((String) related);
                if (place2 == null) {
                    return false;
                }
                showPlacePanel(place2);
                return true;
            });

            mapView.getOverlays().add(marker);
            markers.put(place.getId(), marker);
        }

        updateMarkerSelection();
        mapView.invalidate();
        fitVisiblePlaces();
    }

    private void fitVisiblePlaces() {
        if (mapView == null) {
            return;
        }

        List<GeoPoint> points = new ArrayList<>();
        for (Place place : visiblePlaces) {
            if (place.hasLocation()) {
                points.add(new GeoPoint(place.getLatitude(), place.getLongitude()));
            }
        }

        if (points.isEmpty()) {
            MapEngine.centerOn(mapView,
                    new GeoPoint(MapEngine.LA_PAZ_LAT, MapEngine.LA_PAZ_LNG),
                    MapEngine.LA_PAZ_ZOOM);
        } else {
            MapEngine.fitBounds(mapView, points, FIT_PADDING_PX, MapEngine.FOCUS_ZOOM);
        }
    }

    private void showPlacePanel(Place place) {
        selectedPlace = place;
        binding.tvTourMapCategory.setText(
                PlaceCategories.label(requireContext(), place.getCategory())
                        .toUpperCase(Locale.getDefault()));
        binding.tvTourMapName.setText(place.getName());
        binding.tvTourMapDesc.setText(place.getShortDescription());

        binding.tourMapPanel.animate().cancel();
        binding.tourMapPanel.setAlpha(0f);
        binding.tourMapPanel.setVisibility(View.VISIBLE);
        binding.tourMapPanel.animate().alpha(1f).setDuration(180).start();

        updateMarkerSelection();

        if (mapView != null) {
            MapEngine.centerOn(mapView,
                    new GeoPoint(place.getLatitude(), place.getLongitude()),
                    MapEngine.FOCUS_ZOOM);
        }
    }

    private void hidePlacePanel() {
        if (binding == null) {
            return;
        }
        binding.tourMapPanel.animate().cancel();
        binding.tourMapPanel.setVisibility(View.GONE);
        selectedPlace = null;
        updateMarkerSelection();
    }

    private void updateMarkerSelection() {
        if (mapView == null) {
            return;
        }
        Marker selectedMarker = null;
        for (Map.Entry<String, Marker> entry : markers.entrySet()) {
            boolean selected = selectedPlace != null
                    && entry.getKey().equals(selectedPlace.getId());
            entry.getValue().setIcon(selected ? selectedIcon : placeIcon);
            if (selected) {
                selectedMarker = entry.getValue();
            }
        }

        // El marcador activo se dibuja al final para quedar por encima del resto.
        if (selectedMarker != null) {
            mapView.getOverlays().remove(selectedMarker);
            mapView.getOverlays().add(selectedMarker);
        }
        mapView.invalidate();
    }

    private void zoom(boolean zoomIn) {
        if (mapView == null) {
            return;
        }
        if (zoomIn) {
            mapView.getController().zoomIn();
        } else {
            mapView.getController().zoomOut();
        }
    }

    private String categoryForChip(int chipId) {
        if (chipId == R.id.chip_mirador) {
            return "mirador";
        } else if (chipId == R.id.chip_museo) {
            return "museo";
        } else if (chipId == R.id.chip_naturaleza) {
            return "naturaleza";
        } else if (chipId == R.id.chip_gastronomia) {
            return "gastronomia";
        } else if (chipId == R.id.chip_patrimonio) {
            return "patrimonio";
        }
        return "all";
    }

    private void navigateToPlace(String placeId) {
        Bundle args = new Bundle();
        args.putString("placeId", placeId);
        androidx.navigation.fragment.NavHostFragment.findNavController(this)
                .navigate(R.id.placeDetailFragment, args);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
        // Refresca las portadas por si se aportó una foto nueva.
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mapView != null) {
            mapView.onDetach();
        }
        mapView = null;
        placeIcon = null;
        selectedIcon = null;
        selectedPlace = null;
        markers.clear();
        visiblePlaces = Collections.emptyList();
        adapter = null;
        photoRepository = null;
        binding = null;
    }
}
