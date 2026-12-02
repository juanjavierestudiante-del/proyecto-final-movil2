package com.atajo.app.ui.route;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.PlazaRepository;
import com.atajo.app.data.TransitRepository;
import com.atajo.app.databinding.FragmentRouteBinding;
import com.atajo.app.maps.GpsLocationProvider;
import com.atajo.app.maps.LocationFix;
import com.atajo.app.maps.LocationValidator;
import com.atajo.app.maps.MapEngine;
import com.atajo.app.ml.AtajoIntelligence;
import com.atajo.app.ml.ModelSummary;
import com.atajo.app.models.Place;
import com.atajo.app.routing.Edge;
import com.atajo.app.routing.Node;
import com.atajo.app.routing.OptimizationCriterion;
import com.atajo.app.routing.RoutePlanner;
import com.atajo.app.routing.RouteResult;
import com.atajo.app.routing.RouteSegment;
import com.atajo.app.routing.TransitGraph;
import com.atajo.app.routing.TransportType;
import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareStatus;
import com.atajo.app.routing.fare.FareType;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RouteFragment extends Fragment {

    private static final double SNAP_RADIUS_METERS = 200d;
    private static final int FIT_PADDING_PX = 90;
    private static final int REQUEST_LOCATION_PERMISSION = 1001;

    private FragmentRouteBinding binding;
    private PlaceRepository placeRepository;
    private PlazaRepository plazaRepository;
    private TransitRepository transitRepository;
    private GpsLocationProvider gpsProvider;
    private AtajoIntelligence intelligence;
    private MapView mapView;

    private Marker originMarker;
    private Marker destinationMarker;
    private final List<Marker> plazaMarkers = new ArrayList<>();
    private final List<Marker> routeWaypointMarkers = new ArrayList<>();
    private final List<Polyline> routePolylines = new ArrayList<>();

    private Drawable originIcon;
    private Drawable destinationIcon;
    private Drawable plazaIcon;
    private Drawable gpsIcon;
    private Drawable stationIcon;
    private Drawable stopIcon;
    private Drawable transferIcon;

    private GeoPoint originLatLng;
    private GeoPoint destinationLatLng;
    private boolean pickingDestination;
    private boolean originIsGps;
    private FareType currentFareType = FareType.STUDENT;

    private RoutePlanner.RoutePlan currentPlan;
    private OptimizationCriterion selectedCriterion = OptimizationCriterion.FASTEST;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRouteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        placeRepository = PlaceRepository.getInstance(requireContext());
        plazaRepository = PlazaRepository.getInstance(requireContext());
        transitRepository = TransitRepository.getInstance(requireContext());
        intelligence = AtajoIntelligence.getInstance(requireContext());
        gpsProvider = new GpsLocationProvider(requireContext());
        binding.cardMap.setClipToOutline(true);

        binding.btnSwap.setOnClickListener(v -> swapPoints());
        binding.btnSearch.setOnClickListener(v -> searchRoute());
        binding.btnPickOrigin.setOnClickListener(v -> setPickingDestination(false));
        binding.btnPickDestination.setOnClickListener(v -> setPickingDestination(true));
        binding.btnZoomIn.setOnClickListener(v -> zoom(true));
        binding.btnZoomOut.setOnClickListener(v -> zoom(false));
        binding.btnRecenter.setOnClickListener(v -> fitRouteOrPoints());
        binding.btnFocusRoute.setOnClickListener(v -> fitRouteOrPoints());
        binding.btnUseUmsa.setOnClickListener(v -> applyUmsaOrigin());
        binding.btnUseMyLocation.setOnClickListener(v -> requestGpsOrigin());

        binding.cardAltFastest.setOnClickListener(v -> selectCriterion(OptimizationCriterion.FASTEST));
        binding.cardAltCheapest.setOnClickListener(v -> selectCriterion(OptimizationCriterion.CHEAPEST));
        binding.cardAltFewest.setOnClickListener(v -> selectCriterion(OptimizationCriterion.FEWEST_TRANSFERS));

        binding.toggleFare.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                setFareType(checkedId == R.id.btn_fare_general
                        ? FareType.GENERAL : FareType.STUDENT);
            }
        });

        bindFieldListeners();
        bindPlazasQuickAccess();

        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        } else {
            applyInitialPoints();
        }
        syncFareToggle();
        updateSelector();

        setUpMap();
    }

    private void bindFieldListeners() {
        binding.etOrigin.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                resolveField(true);
            }
        });
        binding.etDestination.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                resolveField(false);
            }
        });
        binding.etOrigin.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                resolveField(true);
                binding.etDestination.requestFocus();
                return true;
            }
            return false;
        });
        binding.etDestination.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchRoute();
                return true;
            }
            return false;
        });
    }

    /**
     * Fila de acceso rápido a las plazas: un toque fija el destino.
     */
    private void bindPlazasQuickAccess() {
        if (binding == null) {
            return;
        }
        binding.containerPlazas.removeAllViews();
        List<Place> plazas = plazaRepository.getPlazas();
        if (plazas.isEmpty()) {
            binding.containerPlazas.setVisibility(View.GONE);
            return;
        }
        binding.containerPlazas.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int gap = Math.round(8 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < plazas.size(); i++) {
            Place plaza = plazas.get(i);
            View chip = inflater.inflate(R.layout.item_plaza_chip,
                    binding.containerPlazas, false);
            TextView name = chip.findViewById(R.id.tv_plaza_chip_name);
            TextView zone = chip.findViewById(R.id.tv_plaza_chip_zone);
            name.setText(plaza.getName());
            zone.setText(plaza.getZone());
            chip.setOnClickListener(v -> selectDestination(plaza));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i < plazas.size() - 1) {
                params.setMarginEnd(gap);
            }
            chip.setLayoutParams(params);
            binding.containerPlazas.addView(chip);
        }
    }

    /**
     * Fija una plaza como destino y conserva el origen actual (UMSA si no se editó).
     */
    private void selectDestination(Place place) {
        if (place == null || !place.hasLocation() || binding == null) {
            return;
        }
        hideKeyboard();
        setPoint(false,
                new GeoPoint(place.getLatitude(), place.getLongitude()),
                place.getName());
        clearRouteFromMap();
        clearResults();
        renderMarkers();
        setPickingDestination(true);
        fitPoints();
    }

    /**
     * Descarta el plan anterior cuando cambia un punto, para no mostrar
     * resultados de un destino que ya no está seleccionado.
     */
    private void clearResults() {
        currentPlan = null;
        if (binding == null) {
            return;
        }
        binding.panelRouteResults.setVisibility(View.GONE);
        binding.tvRouteNoResults.setVisibility(View.GONE);
        binding.tvRouteGeometryNote.setVisibility(View.GONE);
        binding.tvFareNote.setVisibility(View.GONE);
    }

    private void setFareType(FareType type) {
        if (type == null || currentFareType == type) {
            return;
        }
        currentFareType = type;
        // Recalcula las alternativas para reflejar la nueva modalidad.
        if (currentPlan != null && currentPlan.hasAnyRoute()) {
            searchRoute();
        }
    }

    private void syncFareToggle() {
        if (binding == null) {
            return;
        }
        binding.toggleFare.check(currentFareType == FareType.GENERAL
                ? R.id.btn_fare_general : R.id.btn_fare_student);
    }

    /**
     * Restablece el origen predeterminado (Carrera de Informática UMSA).
     */
    private void applyUmsaOrigin() {
        Place umsa = plazaRepository.getDefaultOrigin();
        if (umsa == null) {
            return;
        }
        originIsGps = false;
        applyPlace(true, umsa);
        clearRouteFromMap();
        clearResults();
        renderMarkers();
        fitPoints();
        if (destinationLatLng != null) {
            searchRoute();
        }
    }

    /**
     * Pide permiso solo al pulsar el botón y luego solicita una lectura nueva.
     */
    private void requestGpsOrigin() {
        if (binding == null) {
            return;
        }
        if (gpsProvider == null) {
            gpsProvider = new GpsLocationProvider(requireContext());
        }
        if (!gpsProvider.hasPermission()) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQUEST_LOCATION_PERMISSION);
            return;
        }
        if (!gpsProvider.isLocationEnabled()) {
            showSnackbar(R.string.route_location_disabled);
            return;
        }

        showSnackbar(R.string.route_location_searching);
        gpsProvider.requestCurrentLocation(new GpsLocationProvider.Callback() {
            @Override
            public void onFix(LocationFix fix, LocationValidator.Validity validity,
                              boolean fromLastKnown) {
                if (!isAdded() || binding == null) {
                    return;
                }
                if (!fromLastKnown && validity == LocationValidator.Validity.FRESH) {
                    applyGpsOrigin(fix, false);
                    return;
                }
                showLocationConfirmation(fix, validity, fromLastKnown);
            }

            @Override
            public void onUnavailable(String reason) {
                if (!isAdded() || binding == null) {
                    return;
                }
                int message;
                if (GpsLocationProvider.REASON_DISABLED.equals(reason)) {
                    message = R.string.route_location_disabled;
                } else if (GpsLocationProvider.REASON_PERMISSION.equals(reason)) {
                    message = R.string.route_location_permission_denied;
                } else {
                    message = R.string.route_location_unavailable;
                }
                showSnackbar(message);
            }
        });
    }

    /**
     * Una lectura antigua o imprecisa nunca se usa como origen en silencio.
     */
    private void showLocationConfirmation(LocationFix fix,
                                          LocationValidator.Validity validity,
                                          boolean fromLastKnown) {
        if (binding == null) {
            return;
        }
        long now = System.currentTimeMillis();
        int ageMinutes = (int) Math.max(1L, fix.ageMillis(now) / 60_000L);
        int accuracy = (int) Math.min(9999L, Math.round(fix.getAccuracyMeters()));
        boolean old = fromLastKnown || validity == LocationValidator.Validity.STALE;

        String message;
        int positiveLabel;
        if (old) {
            message = getString(R.string.route_location_old_message, ageMinutes, accuracy);
            positiveLabel = R.string.route_location_use_old;
        } else {
            message = getString(R.string.route_location_imprecise_message, accuracy);
            positiveLabel = R.string.route_location_use_approximate;
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(old ? R.string.route_location_old_title
                        : R.string.route_location_imprecise_title)
                .setMessage(message)
                .setPositiveButton(positiveLabel,
                        (dialog, which) -> applyGpsOrigin(fix, old))
                .setNeutralButton(R.string.route_location_retry,
                        (dialog, which) -> requestGpsOrigin())
                .setNegativeButton(R.string.route_location_cancel, null)
                .show();
    }

    private void applyGpsOrigin(LocationFix fix, boolean previous) {
        if (binding == null || fix == null) {
            return;
        }
        originIsGps = true;
        originLatLng = new GeoPoint(fix.getLatitude(), fix.getLongitude());
        binding.etOrigin.setText(previous
                ? R.string.route_origin_gps_previous : R.string.route_origin_gps);

        clearRouteFromMap();
        clearResults();
        renderMarkers();
        fitPoints();

        if (LocationValidator.isApproximate(fix) || previous) {
            int accuracy = (int) Math.min(9999L, Math.round(fix.getAccuracyMeters()));
            showSnackbar(getString(R.string.route_location_approximate_note, accuracy));
        }

        if (destinationLatLng != null) {
            searchRoute();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION_PERMISSION) {
            return;
        }
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (granted) {
            requestGpsOrigin();
        } else {
            showSnackbar(R.string.route_location_permission_denied);
        }
    }

    private void showSnackbar(int messageRes) {
        showSnackbar(getString(messageRes));
    }

    private void showSnackbar(String message) {
        if (binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    private String formatCost(Double cost) {
        if (cost == null) {
            return getString(R.string.route_cost_unavailable);
        }
        return String.format("Bs %,.2f", cost);
    }

    /**
     * Muestra condiciones de tarjeta y avisa que los costos estimados se
     * comparan de forma conservadora.
     */
    private void updateFareNote(RouteResult route) {
        if (binding == null) {
            return;
        }
        if (route == null) {
            binding.tvFareNote.setVisibility(View.GONE);
            return;
        }
        java.util.LinkedHashSet<String> notes = new java.util.LinkedHashSet<>();
        boolean estimated = false;
        for (RouteSegment seg : route.getSegments()) {
            if (seg.getFareStatus() == FareStatus.ESTIMADO) {
                estimated = true;
            }
            if (seg.getFareStatus() != FareStatus.FREE
                    && seg.getFareCondition() != null
                    && !seg.getFareCondition().trim().isEmpty()) {
                notes.add(seg.getFareCondition().trim());
            }
        }
        if (estimated) {
            notes.add(getString(R.string.fare_note_conservative));
        }
        if (notes.isEmpty()) {
            binding.tvFareNote.setVisibility(View.GONE);
        } else {
            binding.tvFareNote.setText(TextUtils.join("\n", notes));
            binding.tvFareNote.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Marcadores de plazas siempre visibles en el mapa de Llegar rápido.
     */
    private void addPlazaMarkers() {
        if (mapView == null) {
            return;
        }
        for (Marker marker : plazaMarkers) {
            mapView.getOverlays().remove(marker);
        }
        plazaMarkers.clear();

        for (Place plaza : plazaRepository.getPlazas()) {
            if (!plaza.hasLocation()) {
                continue;
            }
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(plaza.getLatitude(), plaza.getLongitude()));
            marker.setIcon(plazaIcon);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle(plaza.getName());
            marker.setSnippet(plaza.getZone());
            marker.setOnMarkerClickListener((m, map) -> {
                selectDestination(plaza);
                return true;
            });
            mapView.getOverlays().add(marker);
            plazaMarkers.add(marker);
        }
        bringBaseMarkersToFront();
    }

    private void applyInitialPoints() {
        // Origen por defecto de la demo: Carrera de Informática UMSA (siempre editable).
        Place defaultOrigin = plazaRepository.getDefaultOrigin();
        if (defaultOrigin == null) {
            defaultOrigin = placeRepository.findById("plaza-murillo");
        }
        applyPlace(true, defaultOrigin);

        String destinationName = getArguments() != null
                ? getArguments().getString("destinationName") : null;
        String destinationId = getArguments() != null
                ? getArguments().getString("destinationId") : null;

        Place destination = null;
        if (destinationId != null) {
            destination = findPlaceById(destinationId);
        }
        if (destination == null && destinationName != null) {
            destination = findPlaceByName(destinationName);
        }

        if (destination != null) {
            applyPlace(false, destination);
        } else if (destinationName != null && !destinationName.trim().isEmpty()) {
            binding.etDestination.setText(destinationName);
            destinationLatLng = null;
        } else {
            applyPlace(false, placeRepository.findById("san-francisco"));
        }
    }

    /**
     * Busca en las plazas primero (coordenadas verificadas) y luego en el
     * catálogo turístico, sin alterar las categorías de Turismo.
     */
    private Place findPlaceById(String id) {
        Place plaza = plazaRepository.findById(id);
        return plaza != null ? plaza : placeRepository.findById(id);
    }

    private Place findPlaceByName(String name) {
        Place plaza = plazaRepository.findByName(name);
        return plaza != null ? plaza : placeRepository.findByName(name);
    }

    private List<Place> allPlaces() {
        List<Place> all = new ArrayList<>(plazaRepository.getAll());
        all.addAll(placeRepository.getAll());
        return all;
    }

    private void applyPlace(boolean origin, Place place) {
        if (place == null || !place.hasLocation()) {
            return;
        }
        setPoint(origin,
                new GeoPoint(place.getLatitude(), place.getLongitude()),
                place.getName());
    }

    private void setUpMap() {
        MapEngine.configure(requireContext());
        mapView = binding.mapView;
        MapEngine.prepare(mapView, requireContext());

        originIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_origin);
        destinationIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_destination);
        plazaIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_place);
        gpsIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_gps);
        stationIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_station);
        stopIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_stop);
        transferIcon = MapEngine.drawable(requireContext(), R.drawable.ic_marker_transfer);

        // Un toque libre en el mapa fija el punto activo (origen o destino).
        mapView.getOverlays().add(0, new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                onMapTap(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        }));

        renderMarkers();
        addPlazaMarkers();
        mapView.invalidate();

        if (currentPlan != null && currentPlan.hasAnyRoute()) {
            displayPlan(currentPlan, selectedCriterion, false);
        } else {
            fitPoints();
        }
    }

    private void onMapTap(GeoPoint point) {
        hideKeyboard();
        Place nearby = findNearestPlace(point);
        GeoPoint target = point;
        String label = getString(R.string.route_map_custom_point);
        if (nearby != null) {
            target = new GeoPoint(nearby.getLatitude(), nearby.getLongitude());
            label = nearby.getName();
        }

        // setPoint espera "origin" (true) / "destino" (false), no el modo activo.
        setPoint(!pickingDestination, target, label);
        clearRouteFromMap();
        clearResults();
        renderMarkers();

        if (originLatLng != null && destinationLatLng != null) {
            fitPoints();
        } else if (mapView != null) {
            MapEngine.centerOn(mapView, target, MapEngine.FOCUS_ZOOM);
        }

        // Después de fijar el origen, el siguiente toque apunta al destino.
        if (!pickingDestination && destinationLatLng == null) {
            setPickingDestination(true);
        }
    }

    private Place findNearestPlace(GeoPoint point) {
        Place nearest = null;
        float bestDistance = Float.MAX_VALUE;
        for (Place place : allPlaces()) {
            if (!place.hasLocation()) {
                continue;
            }
            float[] result = new float[1];
            Location.distanceBetween(point.getLatitude(), point.getLongitude(),
                    place.getLatitude(), place.getLongitude(), result);
            if (result[0] < bestDistance) {
                bestDistance = result[0];
                nearest = place;
            }
        }
        return bestDistance <= SNAP_RADIUS_METERS ? nearest : null;
    }

    private void setPoint(boolean origin, GeoPoint point, String label) {
        if (binding == null) {
            return;
        }
        if (origin) {
            originLatLng = point;
            originIsGps = false;
            binding.etOrigin.setText(label);
        } else {
            destinationLatLng = point;
            binding.etDestination.setText(label);
        }
    }

    /**
     * Mantiene los pines de origen y destino sincronizados con el estado actual.
     */
    private void renderMarkers() {
        if (mapView == null || binding == null) {
            return;
        }

        if (originLatLng != null) {
            if (originMarker == null) {
                originMarker = new Marker(mapView);
                originMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                originMarker.setOnMarkerClickListener((marker, map) -> {
                    setPickingDestination(false);
                    return true;
                });
                mapView.getOverlays().add(originMarker);
            }
            originMarker.setIcon(originIsGps ? gpsIcon : originIcon);
            originMarker.setPosition(originLatLng);
            originMarker.setTitle(binding.etOrigin.getText().toString());
        } else if (originMarker != null) {
            mapView.getOverlays().remove(originMarker);
            originMarker = null;
        }

        if (destinationLatLng != null) {
            if (destinationMarker == null) {
                destinationMarker = new Marker(mapView);
                destinationMarker.setIcon(destinationIcon);
                destinationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                destinationMarker.setOnMarkerClickListener((marker, map) -> {
                    setPickingDestination(true);
                    return true;
                });
                mapView.getOverlays().add(destinationMarker);
            }
            destinationMarker.setPosition(destinationLatLng);
            destinationMarker.setTitle(binding.etDestination.getText().toString());
        } else if (destinationMarker != null) {
            mapView.getOverlays().remove(destinationMarker);
            destinationMarker = null;
        }

        bringBaseMarkersToFront();
        mapView.invalidate();
    }

    /**
     * Los pines de plazas y de origen/destino siempre se dibujan por encima del recorrido.
     */
    private void bringBaseMarkersToFront() {
        if (mapView == null) {
            return;
        }
        for (Marker marker : plazaMarkers) {
            mapView.getOverlays().remove(marker);
            mapView.getOverlays().add(marker);
        }
        if (originMarker != null) {
            mapView.getOverlays().remove(originMarker);
            mapView.getOverlays().add(originMarker);
        }
        if (destinationMarker != null) {
            mapView.getOverlays().remove(destinationMarker);
            mapView.getOverlays().add(destinationMarker);
        }
    }

    private void fitPoints() {
        if (mapView == null) {
            return;
        }

        if (originLatLng != null && destinationLatLng != null) {
            float[] distance = new float[1];
            Location.distanceBetween(
                    originLatLng.getLatitude(), originLatLng.getLongitude(),
                    destinationLatLng.getLatitude(), destinationLatLng.getLongitude(),
                    distance);

            if (distance[0] < 120f) {
                GeoPoint middle = new GeoPoint(
                        (originLatLng.getLatitude() + destinationLatLng.getLatitude()) / 2d,
                        (originLatLng.getLongitude() + destinationLatLng.getLongitude()) / 2d);
                MapEngine.centerOn(mapView, middle, 17d);
            } else {
                List<GeoPoint> points = new ArrayList<>();
                points.add(originLatLng);
                points.add(destinationLatLng);
                fitTo(points);
            }
        } else if (originLatLng != null) {
            MapEngine.centerOn(mapView, originLatLng, MapEngine.FOCUS_ZOOM);
        } else if (destinationLatLng != null) {
            MapEngine.centerOn(mapView, destinationLatLng, MapEngine.FOCUS_ZOOM);
        } else {
            MapEngine.centerOn(mapView,
                    new GeoPoint(MapEngine.LA_PAZ_LAT, MapEngine.LA_PAZ_LNG),
                    MapEngine.LA_PAZ_ZOOM);
        }
    }

    private void fitRouteOrPoints() {
        if (mapView == null) {
            return;
        }

        RouteResult currentRoute = getRouteForCriterion(selectedCriterion);
        if (currentRoute != null && !currentRoute.getSegments().isEmpty()) {
            List<GeoPoint> points = new ArrayList<>();
            if (originLatLng != null) {
                points.add(originLatLng);
            }
            if (destinationLatLng != null) {
                points.add(destinationLatLng);
            }
            TransitGraph graph = transitRepository.getGraph();
            for (RouteSegment seg : currentRoute.getSegments()) {
                points.addAll(resolveSegmentPoints(seg, graph));
            }
            if (!points.isEmpty()) {
                fitTo(points);
                return;
            }
        }
        fitPoints();
    }

    private void fitTo(List<GeoPoint> points) {
        if (mapView == null) {
            return;
        }
        MapEngine.fitBounds(mapView, points, FIT_PADDING_PX, MapEngine.FOCUS_ZOOM);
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

    private boolean resolveField(boolean origin) {
        if (binding == null) {
            return false;
        }
        EditText field = origin ? binding.etOrigin : binding.etDestination;
        String text = field.getText().toString().trim();

        if (text.isEmpty()) {
            if (origin) {
                originLatLng = null;
            } else {
                destinationLatLng = null;
            }
            clearRouteFromMap();
            renderMarkers();
            fitPoints();
            return true;
        }

        // Un punto elegido libremente en el mapa ya tiene coordenadas válidas.
        if (text.equals(getString(R.string.route_map_custom_point))) {
            return origin ? originLatLng != null : destinationLatLng != null;
        }

        // La ubicación GPS no es un lugar del catálogo: conserva sus coordenadas.
        if (origin && originIsGps
                && (text.equals(getString(R.string.route_origin_gps))
                || text.equals(getString(R.string.route_origin_gps_previous)))) {
            return originLatLng != null;
        }

        Place place = findPlaceByName(text);
        if (place == null || !place.hasLocation()) {
            return false;
        }

        setPoint(origin,
                new GeoPoint(place.getLatitude(), place.getLongitude()),
                place.getName());
        clearRouteFromMap();
        renderMarkers();
        fitPoints();
        return true;
    }

    private void swapPoints() {
        if (binding == null) {
            return;
        }
        String originText = binding.etOrigin.getText().toString();
        String destinationText = binding.etDestination.getText().toString();
        GeoPoint previousOrigin = originLatLng;

        originLatLng = destinationLatLng;
        destinationLatLng = previousOrigin;
        originIsGps = false;
        binding.etOrigin.setText(destinationText);
        binding.etDestination.setText(originText);

        binding.btnSwap.animate()
                .rotationBy(180f)
                .setDuration(220)
                .start();

        clearRouteFromMap();
        clearResults();
        renderMarkers();
        fitPoints();
    }

    private void searchRoute() {
        if (binding == null) {
            return;
        }
        String origin = binding.etOrigin.getText().toString().trim();
        String destination = binding.etDestination.getText().toString().trim();

        if (origin.isEmpty() || destination.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.route_search_empty, Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.btnSearch)
                    .show();
            return;
        }

        List<Integer> checkedTransportIds = binding.chipGroupTransport.getCheckedChipIds();
        if (checkedTransportIds.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.route_transport_required, Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.btnSearch)
                    .show();
            return;
        }

        boolean originResolved = resolveField(true);
        boolean destinationResolved = resolveField(false);
        if (!originResolved || !destinationResolved) {
            hideKeyboard();
            setPickingDestination(originResolved);
            Snackbar.make(binding.getRoot(), R.string.route_map_resolve_hint,
                            Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.btnSearch)
                    .show();
            return;
        }

        hideKeyboard();

        Set<TransportType> allowedTransports = new HashSet<>();
        List<String> transportLabels = new ArrayList<>();
        if (binding.chipTeleferico.isChecked()) {
            allowedTransports.add(TransportType.TELEFERICO);
            transportLabels.add(getString(R.string.route_transport_teleferico));
        }
        if (binding.chipMinibus.isChecked()) {
            allowedTransports.add(TransportType.MINIBUS);
            transportLabels.add(getString(R.string.route_transport_minibus));
        }
        if (binding.chipMicro.isChecked()) {
            allowedTransports.add(TransportType.MICRO);
            transportLabels.add(getString(R.string.route_transport_micro));
        }
        if (binding.chipWalk.isChecked()) {
            allowedTransports.add(TransportType.WALK);
            transportLabels.add(getString(R.string.route_transport_walk));
        }

        TransitGraph graph = transitRepository.getGraph();
        intelligence.resetDiagnostics();
        RoutePlanner planner = new RoutePlanner(graph, intelligence.getEstimator());
        FarePolicy farePolicy = FarePolicies.forType(currentFareType);
        if (originIsGps) {
            currentPlan = planner.calculateGpsAlternatives(
                    originLatLng.getLatitude(), originLatLng.getLongitude(), origin,
                    destinationLatLng.getLatitude(), destinationLatLng.getLongitude(), destination,
                    allowedTransports, farePolicy);
        } else {
            currentPlan = planner.calculateAlternatives(
                    originLatLng.getLatitude(), originLatLng.getLongitude(), origin,
                    destinationLatLng.getLatitude(), destinationLatLng.getLongitude(), destination,
                    allowedTransports, farePolicy);
        }

        if (!currentPlan.hasAnyRoute()) {
            binding.panelRouteResults.setVisibility(View.GONE);
            binding.tvRouteNoResults.setText(
                    RoutePlanner.REASON_NO_PEDESTRIAN_CONNECTION.equals(
                            currentPlan.getNoRouteReason())
                            ? R.string.route_no_pedestrian_connection
                            : R.string.route_no_results);
            binding.tvRouteNoResults.setVisibility(View.VISIBLE);
            clearRouteFromMap();
            fitPoints();
            return;
        }

        binding.tvRouteNoResults.setText(R.string.route_no_results);
        binding.tvRouteNoResults.setVisibility(View.GONE);
        binding.panelRouteResults.setVisibility(View.VISIBLE);

        if (!transportLabels.isEmpty()) {
            String joined = TextUtils.join(", ", transportLabels);
            binding.tvRouteMetaHint.setText(getString(R.string.route_demo_note_filtered, joined));
        } else {
            binding.tvRouteMetaHint.setText(R.string.route_demo_note);
        }

        // Selección inicial preferida
        if (currentPlan.getFastest() != null) {
            selectedCriterion = OptimizationCriterion.FASTEST;
        } else if (currentPlan.getFewestTransfers() != null) {
            selectedCriterion = OptimizationCriterion.FEWEST_TRANSFERS;
        } else {
            selectedCriterion = OptimizationCriterion.CHEAPEST;
        }

        displayPlan(currentPlan, selectedCriterion, true);
        updateModelNote();
        scrollToResults();
    }

    private void scrollToResults() {
        if (binding == null) {
            return;
        }
        binding.getRoot().post(() -> {
            if (binding != null) {
                binding.getRoot().smoothScrollTo(0,
                        Math.max(0, binding.panelRouteResults.getTop()));
            }
        });
    }

    private void updateModelNote() {
        if (binding == null || intelligence == null) {
            return;
        }
        ModelSummary summary = intelligence.getSummary();
        if (summary.isActive()) {
            binding.tvModelNote.setText(R.string.model_note_active);
        } else {
            binding.tvModelNote.setText(getString(R.string.model_note_inactive,
                    summary.getInactiveReason()));
        }
        binding.tvModelNote.setVisibility(View.VISIBLE);
        binding.tvModelNote.setOnClickListener(v ->
                new ModelInfoBottomSheet().show(getParentFragmentManager(), "model_info"));

        if (summary.getClampedCount() > 0) {
            Log.w("AtajoML", "Predicciones limitadas por clamp: "
                    + summary.getClampedCount()
                    + (summary.getLastClamp().isEmpty()
                    ? "" : " · " + summary.getLastClamp()));
        }
    }

    private void selectCriterion(OptimizationCriterion criterion) {
        if (currentPlan == null || criterion == selectedCriterion) {
            return;
        }
        RouteResult route = getRouteForCriterion(criterion);
        if (route == null) {
            return;
        }
        selectedCriterion = criterion;
        displayPlan(currentPlan, selectedCriterion, true);
    }

    private RouteResult getRouteForCriterion(OptimizationCriterion criterion) {
        if (currentPlan == null) {
            return null;
        }
        switch (criterion) {
            case FASTEST:
                return currentPlan.getFastest();
            case CHEAPEST:
                return currentPlan.getCheapest();
            case FEWEST_TRANSFERS:
                return currentPlan.getFewestTransfers();
            default:
                return currentPlan.getFastest();
        }
    }

    private void displayPlan(RoutePlanner.RoutePlan plan, OptimizationCriterion criterion,
                             boolean animateCamera) {
        if (binding == null) {
            return;
        }

        // 1. Vincular tarjetas de alternativas
        bindCardAlternative(binding.cardAltFastest,
                binding.tvAltFastestTime, binding.tvAltFastestCost, binding.tvAltFastestBadge,
                plan.getFastest(), criterion == OptimizationCriterion.FASTEST,
                R.color.brand_teal, R.color.teal_container);

        bindCardAlternative(binding.cardAltCheapest,
                binding.tvAltCheapestTime, binding.tvAltCheapestCost, binding.tvAltCheapestBadge,
                plan.getCheapest(), criterion == OptimizationCriterion.CHEAPEST,
                R.color.brand_coral, R.color.coral_container);

        bindCardAlternative(binding.cardAltFewest,
                binding.tvAltFewestTime, binding.tvAltFewestCost, binding.tvAltFewestBadge,
                plan.getFewestTransfers(), criterion == OptimizationCriterion.FEWEST_TRANSFERS,
                R.color.brand_deep, R.color.navy_container);

        // 2. Vincular detalles e instrucciones de la alternativa seleccionada
        RouteResult selectedRoute = getRouteForCriterion(criterion);
        if (selectedRoute != null) {
            bindSelectedRouteDetails(selectedRoute, criterion);
            drawRouteOnMap(selectedRoute, animateCamera);
        } else {
            clearRouteFromMap();
        }
    }

    private void bindCardAlternative(MaterialCardView card,
                                     TextView tvTime, TextView tvCost, TextView tvBadge,
                                     RouteResult route, boolean isSelected,
                                     int strokeColorRes, int selectedContainerRes) {
        if (route == null) {
            card.setVisibility(View.INVISIBLE);
            return;
        }
        card.setVisibility(View.VISIBLE);

        tvTime.setText(getString(R.string.route_time_format, route.getTotalDurationMinutes()));
        tvCost.setText(formatCost(route.getTotalCost()));

        String distanceStr = formatDistance(route.getTotalDistanceMeters());
        String transferStr = route.getTransfers() == 0 ? "Directo" : route.getTransfers() + " tr.";
        tvBadge.setText(getString(R.string.route_summary_badge_format, distanceStr, transferStr));

        int strokeColor = ContextCompat.getColor(requireContext(),
                isSelected ? strokeColorRes : R.color.line);
        int strokeWidthPx = Math.round((isSelected ? 2f : 1f)
                * getResources().getDisplayMetrics().density);
        int bgColor = ContextCompat.getColor(requireContext(),
                isSelected ? selectedContainerRes : R.color.surface_card);

        card.setStrokeColor(strokeColor);
        card.setStrokeWidth(strokeWidthPx);
        card.setCardBackgroundColor(bgColor);
    }

    private void bindSelectedRouteDetails(RouteResult route, OptimizationCriterion criterion) {
        String title;
        switch (criterion) {
            case FASTEST:
                title = getString(R.string.route_demo_fastest);
                break;
            case CHEAPEST:
                title = getString(R.string.route_demo_cheapest);
                break;
            case FEWEST_TRANSFERS:
                title = getString(R.string.route_demo_fewest);
                break;
            default:
                title = "Ruta calculada";
                break;
        }
        binding.tvSelectedAltTitle.setText(
                title + " · " + route.getTotalDurationMinutes() + " min");

        String distanceFormatted = formatDistance(route.getTotalDistanceMeters());
        String costFormatted;
        if (route.getTotalCost() == null) {
            costFormatted = getString(R.string.route_cost_unavailable);
        } else if (route.getTransfers() == 0) {
            costFormatted = getString(R.string.route_cost_no_transfers_format, route.getTotalCost());
        } else if (route.getTransfers() == 1) {
            costFormatted = getString(R.string.route_cost_one_transfer_format, route.getTotalCost());
        } else {
            costFormatted = getString(R.string.route_cost_transfers_format,
                    route.getTotalCost(), route.getTransfers());
        }

        binding.tvSelectedAltSummary.setText(distanceFormatted + " · " + costFormatted);

        // Aviso de honestidad: caminatas sin geometría de calles (solo respaldo).
        boolean hasEstimatedWalk = false;
        for (RouteSegment seg : route.getSegments()) {
            if (seg.getTransportType() == TransportType.WALK && seg.getPath().isEmpty()) {
                hasEstimatedWalk = true;
                break;
            }
        }
        binding.tvRouteGeometryNote.setVisibility(hasEstimatedWalk ? View.VISIBLE : View.GONE);
        updateFareNote(route);

        // Llenar pasos dinámicos
        binding.containerRouteSteps.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<RouteSegment> segments = route.getSegments();

        if (segments.isEmpty()) {
            for (String singleInst : route.getInstructions()) {
                View stepView = inflater.inflate(R.layout.item_route_step,
                        binding.containerRouteSteps, false);
                TextView tvInst = stepView.findViewById(R.id.tv_step_instruction);
                TextView tvMeta = stepView.findViewById(R.id.tv_step_meta);
                stepView.findViewById(R.id.step_divider_line).setVisibility(View.GONE);
                tvInst.setText(singleInst);
                tvMeta.setVisibility(View.GONE);
                binding.containerRouteSteps.addView(stepView);
            }
            return;
        }

        for (int i = 0; i < segments.size(); i++) {
            RouteSegment seg = segments.get(i);
            boolean isLast = (i == segments.size() - 1);

            View stepView = inflater.inflate(R.layout.item_route_step,
                    binding.containerRouteSteps, false);
            ImageView ivIcon = stepView.findViewById(R.id.iv_step_icon);
            FrameLayout iconContainer = stepView.findViewById(R.id.step_icon_container);
            View divider = stepView.findViewById(R.id.step_divider_line);
            TextView tvInst = stepView.findViewById(R.id.tv_step_instruction);
            TextView tvMeta = stepView.findViewById(R.id.tv_step_meta);

            divider.setVisibility(isLast ? View.GONE : View.VISIBLE);

            int iconRes;
            int tintRes;
            int bgRes;

            switch (seg.getTransportType()) {
                case TELEFERICO:
                    iconRes = R.drawable.ic_teleferico;
                    tintRes = R.color.brand_teal_dark;
                    bgRes = R.drawable.bg_circle_teal;
                    break;
                case MINIBUS:
                    iconRes = R.drawable.ic_bus;
                    tintRes = R.color.brand_coral_dark;
                    bgRes = R.drawable.bg_circle_coral;
                    break;
                case MICRO:
                    iconRes = R.drawable.ic_bus;
                    tintRes = R.color.route_micro_dark;
                    bgRes = R.drawable.bg_badge_light;
                    break;
                case WALK:
                default:
                    iconRes = R.drawable.ic_walk;
                    tintRes = R.color.text_secondary;
                    bgRes = R.drawable.bg_circle_white;
                    break;
            }

            ivIcon.setImageResource(iconRes);
            ivIcon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), tintRes)));
            iconContainer.setBackground(ContextCompat.getDrawable(requireContext(), bgRes));

            tvInst.setText(seg.getInstruction());

            String meta = formatDistance(seg.getDistanceMeters()) + " · "
                    + seg.getDurationMinutes() + " min";
            if (seg.getCost() != null && seg.getCost() > 0) {
                meta += String.format(" · Bs %,.2f", seg.getCost());
            }
            if (seg.getFareStatus() == FareStatus.ESTIMADO) {
                meta += " · " + getString(R.string.fare_status_estimado);
            } else if (seg.getFareStatus() == FareStatus.PREFERENCIAL) {
                meta += " · " + getString(R.string.fare_status_preferencial);
            }
            tvMeta.setText(meta);

            binding.containerRouteSteps.addView(stepView);
        }
    }

    private String formatDistance(double meters) {
        if (meters < 1000) {
            return getString(R.string.route_distance_meters_format, Math.round(meters));
        } else {
            return getString(R.string.route_distance_km_format, meters / 1000.0);
        }
    }

    private void drawRouteOnMap(RouteResult route, boolean animateCamera) {
        clearRouteFromMap();
        if (mapView == null || route == null) {
            return;
        }

        renderMarkers();

        TransitGraph graph = transitRepository.getGraph();
        List<RouteSegment> segments = route.getSegments();
        List<GeoPoint> boundsPoints = new ArrayList<>();

        if (originLatLng != null) {
            boundsPoints.add(originLatLng);
        }
        if (destinationLatLng != null) {
            boundsPoints.add(destinationLatLng);
        }

        float density = getResources().getDisplayMetrics().density;
        float walkWidth = 8f * density;
        float transitWidth = 12f * density;
        float dashOn = 18f * density;
        float dashOff = 12f * density;

        int walkColor = ContextCompat.getColor(requireContext(), R.color.route_walk);
        int telefericoColor = ContextCompat.getColor(requireContext(), R.color.route_teleferico);
        int minibusColor = ContextCompat.getColor(requireContext(), R.color.route_minibus);
        int microColor = ContextCompat.getColor(requireContext(), R.color.route_micro);

        for (int i = 0; i < segments.size(); i++) {
            RouteSegment seg = segments.get(i);
            List<GeoPoint> points = resolveSegmentPoints(seg, graph);
            if (points.size() < 2) {
                continue;
            }
            boundsPoints.addAll(points);

            Polyline line = new Polyline(mapView);
            line.setPoints(points);
            line.setGeodesic(false);
            line.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
            line.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);

            switch (seg.getTransportType()) {
                case TELEFERICO:
                    line.setColor(telefericoColor);
                    line.setWidth(transitWidth);
                    break;
                case MINIBUS:
                    line.setColor(minibusColor);
                    line.setWidth(transitWidth);
                    break;
                case MICRO:
                    line.setColor(microColor);
                    line.setWidth(transitWidth);
                    break;
                case WALK:
                default:
                    line.setColor(walkColor);
                    line.setWidth(walkWidth);
                    line.getOutlinePaint().setPathEffect(
                            new DashPathEffect(new float[]{dashOn, dashOff}, 0f));
                    break;
            }

            mapView.getOverlays().add(line);
            routePolylines.add(line);

            addSegmentMarkers(seg, i, segments, graph);
        }

        bringBaseMarkersToFront();
        mapView.invalidate();

        if (animateCamera && !boundsPoints.isEmpty()) {
            fitTo(boundsPoints);
        }
    }

    private void addSegmentMarkers(RouteSegment currentSeg, int index,
                                   List<RouteSegment> allSegments, TransitGraph graph) {
        if (mapView == null) {
            return;
        }

        // Marcador en el nodo final del segmento si es un nodo de la red y no el destino final.
        String toId = currentSeg.getToNodeId();
        if (toId == null || toId.startsWith("__user_") || index >= allSegments.size() - 1) {
            return;
        }

        Node toNode = graph.getNode(toId);
        if (toNode == null) {
            return;
        }

        RouteSegment nextSeg = allSegments.get(index + 1);

        // Transbordo: cambio de línea de transporte o cambio de modo entre vehículos.
        boolean isTransfer = (currentSeg.getTransportType() != nextSeg.getTransportType())
                || (currentSeg.getTransportType() != TransportType.WALK
                && nextSeg.getTransportType() != TransportType.WALK);

        Drawable icon;
        String snippet;
        if (isTransfer) {
            icon = transferIcon;
            snippet = "Punto de transbordo";
        } else if (currentSeg.getTransportType() == TransportType.TELEFERICO
                || nextSeg.getTransportType() == TransportType.TELEFERICO) {
            icon = stationIcon;
            snippet = currentSeg.getLineName();
        } else {
            icon = stopIcon;
            snippet = currentSeg.getLineName();
        }

        Marker marker = new Marker(mapView);
        marker.setPosition(new GeoPoint(toNode.getLatitude(), toNode.getLongitude()));
        marker.setIcon(icon);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        marker.setTitle(toNode.getName());
        marker.setSnippet(snippet);

        mapView.getOverlays().add(marker);
        routeWaypointMarkers.add(marker);
    }

    private List<GeoPoint> resolveSegmentPoints(RouteSegment seg, TransitGraph graph) {
        List<GeoPoint> result = new ArrayList<>();

        // Solo se dibuja geometria verificada. Un enlace estimado no tiene
        // trazado real: no se dibuja una linea recta que podria cruzar
        // edificios o zonas no transitables.
        if (seg.getPath() != null && !seg.getPath().isEmpty()) {
            for (Edge.GeoPoint gp : seg.getPath()) {
                result.add(new GeoPoint(gp.getLatitude(), gp.getLongitude()));
            }
        }
        return result;
    }

    private void clearRouteFromMap() {
        if (mapView != null) {
            for (Polyline poly : routePolylines) {
                mapView.getOverlays().remove(poly);
            }
            for (Marker marker : routeWaypointMarkers) {
                mapView.getOverlays().remove(marker);
            }
            mapView.invalidate();
        }
        routePolylines.clear();
        routeWaypointMarkers.clear();
    }

    private void setPickingDestination(boolean destination) {
        pickingDestination = destination;
        updateSelector();
    }

    private void updateSelector() {
        if (binding == null) {
            return;
        }
        int white = ContextCompat.getColor(requireContext(), R.color.white);
        int secondary = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        int deep = ContextCompat.getColor(requireContext(), R.color.brand_deep);
        int teal = ContextCompat.getColor(requireContext(), R.color.brand_teal);
        int coral = ContextCompat.getColor(requireContext(), R.color.brand_coral);

        binding.btnPickOrigin.setBackgroundTintList(ColorStateList.valueOf(
                pickingDestination ? white : teal));
        binding.btnPickOrigin.setTextColor(pickingDestination ? secondary : deep);

        binding.btnPickDestination.setBackgroundTintList(ColorStateList.valueOf(
                pickingDestination ? coral : white));
        binding.btnPickDestination.setTextColor(pickingDestination ? deep : secondary);

        binding.tvMapStatus.setText(pickingDestination
                ? R.string.route_map_hint_destination
                : R.string.route_map_hint_origin);
    }

    private void restoreState(Bundle state) {
        if (state.containsKey("originLat")) {
            originLatLng = new GeoPoint(
                    state.getDouble("originLat"), state.getDouble("originLng"));
            binding.etOrigin.setText(state.getString("originLabel", ""));
        }
        if (state.containsKey("destinationLat")) {
            destinationLatLng = new GeoPoint(
                    state.getDouble("destinationLat"), state.getDouble("destinationLng"));
            binding.etDestination.setText(state.getString("destinationLabel", ""));
        }
        pickingDestination = state.getBoolean("pickingDestination", false);
        originIsGps = state.getBoolean("originIsGps", false);
        String fareType = state.getString("fareType");
        if (fareType != null) {
            try {
                currentFareType = FareType.valueOf(fareType);
            } catch (IllegalArgumentException ignored) {
                currentFareType = FareType.STUDENT;
            }
        }
        if (state.containsKey("selectedCriterion")) {
            String critName = state.getString("selectedCriterion");
            if (critName != null) {
                try {
                    selectedCriterion = OptimizationCriterion.valueOf(critName);
                } catch (IllegalArgumentException ignored) {
                    // Se mantiene el criterio por defecto.
                }
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding == null) {
            return;
        }
        if (originLatLng != null) {
            outState.putDouble("originLat", originLatLng.getLatitude());
            outState.putDouble("originLng", originLatLng.getLongitude());
            outState.putString("originLabel", binding.etOrigin.getText().toString());
        }
        if (destinationLatLng != null) {
            outState.putDouble("destinationLat", destinationLatLng.getLatitude());
            outState.putDouble("destinationLng", destinationLatLng.getLongitude());
            outState.putString("destinationLabel",
                    binding.etDestination.getText().toString());
        }
        outState.putBoolean("pickingDestination", pickingDestination);
        outState.putBoolean("originIsGps", originIsGps);
        outState.putString("fareType", currentFareType.name());
        if (selectedCriterion != null) {
            outState.putString("selectedCriterion", selectedCriterion.name());
        }
    }

    private void hideKeyboard() {
        View focus = requireActivity().getCurrentFocus();
        if (focus == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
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
        clearRouteFromMap();
        if (mapView != null) {
            mapView.onDetach();
        }
        if (gpsProvider != null) {
            gpsProvider.cancel();
            gpsProvider = null;
        }
        intelligence = null;
        mapView = null;
        originMarker = null;
        destinationMarker = null;
        plazaMarkers.clear();
        originIcon = null;
        destinationIcon = null;
        plazaIcon = null;
        gpsIcon = null;
        stationIcon = null;
        stopIcon = null;
        transferIcon = null;
        binding = null;
    }
}
