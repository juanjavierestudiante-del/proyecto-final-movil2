package com.atajo.app.maps;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Configuración del mapa de OpenStreetMap (osmdroid).
 *
 * Atajo usa OpenStreetMap porque no exige clave de API ni cuenta de facturación.
 * Las teselas son gratuitas y se cachean en el almacenamiento de la app.
 */
public final class MapEngine {

    public static final double LA_PAZ_LAT = -16.4990;
    public static final double LA_PAZ_LNG = -68.1358;
    public static final double LA_PAZ_ZOOM = 14.2;
    public static final double FOCUS_ZOOM = 16.0;

    /** Identifica la app ante el servidor de teselas, como exige la política de OSM. */
    private static final String USER_AGENT = "Atajo/1.0 (demo academica; com.atajo.app)";

    private static boolean configured;

    private MapEngine() {
    }

    /**
     * Debe invocarse antes de que el MapView empiece a pedir teselas.
     */
    public static void configure(@NonNull Context context) {
        if (configured) {
            return;
        }
        Context app = context.getApplicationContext();

        IConfigurationProvider config = Configuration.getInstance();
        config.load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        config.setUserAgentValue(USER_AGENT);

        File base = new File(app.getCacheDir(), "osmdroid");
        File tiles = new File(base, "tiles");
        if (!tiles.exists() && !tiles.mkdirs()) {
            // Sin caché propia osmdroid usa su directorio por defecto.
            configured = true;
            return;
        }
        config.setOsmdroidBasePath(base);
        config.setOsmdroidTileCache(tiles);

        configured = true;
    }

    /**
     * Aplica teselas, controles y atribución de OpenStreetMap.
     */
    public static void prepare(@NonNull MapView mapView, @NonNull Context context) {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);
        mapView.getController().setZoom(LA_PAZ_ZOOM);
        mapView.getController().setCenter(new GeoPoint(LA_PAZ_LAT, LA_PAZ_LNG));
        mapView.getOverlays().add(new CopyrightOverlay(context));

        // El mapa vive dentro de un NestedScrollView: sin esto, arrastrar el mapa
        // desplazaría la página en lugar de mover la vista.
        mapView.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                    if (view.getParent() != null) {
                        view.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (view.getParent() != null) {
                        view.getParent().requestDisallowInterceptTouchEvent(false);
                    }
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /**
     * Ajusta la cámara para que se vean todos los puntos.
     *
     * osmdroid entra en bucle infinito en {@code zoomToBoundingBox} si el MapView
     * todavía no tiene tamaño (0×0), algo habitual al crear el fragmento. Por eso
     * la operación se pospone hasta el primer layout.
     */
    public static void fitBounds(@NonNull MapView mapView,
                                 @NonNull List<GeoPoint> points,
                                 int paddingPx,
                                 double fallbackZoom) {
        if (points.isEmpty()) {
            return;
        }
        List<GeoPoint> copy = new ArrayList<>(points);
        if (mapView.getWidth() > 0 && mapView.getHeight() > 0) {
            applyFit(mapView, copy, paddingPx, fallbackZoom);
        } else {
            runAfterLayout(mapView, () -> applyFit(mapView, copy, paddingPx, fallbackZoom));
        }
    }

    /**
     * Centra el mapa en un punto, esperando al layout si aún no hay tamaño.
     */
    public static void centerOn(@NonNull MapView mapView,
                                @NonNull GeoPoint point,
                                double zoom) {
        if (mapView.getWidth() > 0 && mapView.getHeight() > 0) {
            mapView.getController().setZoom(zoom);
            mapView.getController().animateTo(point);
        } else {
            runAfterLayout(mapView, () -> centerOn(mapView, point, zoom));
        }
    }

    private static void runAfterLayout(@NonNull MapView mapView, @NonNull Runnable action) {
        mapView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (v.getWidth() > 0 && v.getHeight() > 0) {
                    v.removeOnLayoutChangeListener(this);
                    action.run();
                }
            }
        });
    }

    private static void applyFit(@NonNull MapView mapView,
                                 @NonNull List<GeoPoint> points,
                                 int paddingPx,
                                 double fallbackZoom) {
        if (points.size() == 1) {
            centerOn(mapView, points.get(0), fallbackZoom);
            return;
        }

        BoundingBox box = boundsOf(points);
        if (box == null) {
            return;
        }

        // Una caja sin área (puntos alineados o coincidentes) rompe el cálculo
        // de zoom de osmdroid: se amplía hasta un mínimo de ~50 m.
        double minSpan = 0.0005d;
        double spanLat = box.getLatNorth() - box.getLatSouth();
        double spanLon = box.getLonEast() - box.getLonWest();
        if (spanLat < minSpan || spanLon < minSpan) {
            double centerLat = box.getCenterLatitude();
            double centerLon = box.getCenterLongitude();
            box = new BoundingBox(centerLat + minSpan / 2d, centerLon + minSpan / 2d,
                    centerLat - minSpan / 2d, centerLon - minSpan / 2d);
        }

        int maxPadding = Math.min(mapView.getWidth(), mapView.getHeight()) / 2 - 1;
        int padding = Math.max(0, Math.min(paddingPx, maxPadding));
        mapView.zoomToBoundingBox(box, true, padding);
    }

    /**
     * Caja que contiene todos los puntos, o null si la lista está vacía.
     */
    public static BoundingBox boundsOf(List<GeoPoint> points) {
        if (points == null || points.isEmpty()) {
            return null;
        }
        double north = -90d;
        double south = 90d;
        double east = -180d;
        double west = 180d;
        for (GeoPoint p : points) {
            north = Math.max(north, p.getLatitude());
            south = Math.min(south, p.getLatitude());
            east = Math.max(east, p.getLongitude());
            west = Math.min(west, p.getLongitude());
        }
        return new BoundingBox(north, east, south, west);
    }

    public static Drawable drawable(@NonNull Context context, @DrawableRes int res) {
        return AppCompatResources.getDrawable(context, res);
    }
}
