package com.atajo.app.ml;

import com.atajo.app.routing.TransportType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parser CSV del dataset sintetico. No usa dependencias externas.
 */
public final class TravelTimeDatasetParser {

    public static final String HEADER =
            "id,distance_m,mode,boarding,transfers_at_boarding,peak,rain,duration_min";

    private TravelTimeDatasetParser() {
    }

    public static TravelTimeDataset parse(String csv) {
        List<TravelTimeSample> samples = new ArrayList<>();
        boolean headerFound = false;
        String[] lines = csv.split("\\r?\\n", -1);
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (!headerFound) {
                if (!HEADER.equals(line)) {
                    throw new IllegalArgumentException(
                            "Cabecera CSV inesperada: " + line);
                }
                headerFound = true;
                continue;
            }
            samples.add(parseRow(line, samples.size() + 1));
        }
        if (!headerFound) {
            throw new IllegalArgumentException("Falta la cabecera del dataset");
        }
        if (samples.isEmpty()) {
            throw new IllegalArgumentException("El dataset no tiene filas");
        }
        return new TravelTimeDataset(samples);
    }

    private static TravelTimeSample parseRow(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != 8) {
            throw new IllegalArgumentException(
                    "Fila " + lineNumber + ": se esperaban 8 columnas, hay " + parts.length);
        }
        try {
            String id = parts[0].trim();
            double distance = Double.parseDouble(parts[1].trim());
            TransportType mode = TransportType.valueOf(
                    parts[2].trim().toUpperCase(Locale.ROOT));
            boolean boarding = parseBoolean(parts[3].trim(), lineNumber);
            int transfers = Integer.parseInt(parts[4].trim());
            boolean peak = parseBoolean(parts[5].trim(), lineNumber);
            boolean rain = parseBoolean(parts[6].trim(), lineNumber);
            double duration = Double.parseDouble(parts[7].trim());

            if (id.isEmpty()) {
                throw new IllegalArgumentException("Fila " + lineNumber + ": id vacio");
            }
            if (distance < 0) {
                throw new IllegalArgumentException(
                        "Fila " + lineNumber + ": distancia negativa");
            }
            if (transfers < 0 || transfers > 3) {
                throw new IllegalArgumentException(
                        "Fila " + lineNumber + ": transfers_at_boarding fuera de rango");
            }
            if (duration <= 0) {
                throw new IllegalArgumentException(
                        "Fila " + lineNumber + ": duration_min debe ser positiva");
            }
            if (mode == TransportType.WALK && boarding) {
                throw new IllegalArgumentException(
                        "Fila " + lineNumber + ": una caminata no puede abordar");
            }
            return new TravelTimeSample(id, distance, mode, boarding,
                    transfers, peak, rain, duration);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Fila " + lineNumber + ": numero invalido (" + e.getMessage() + ")", e);
        }
    }

    private static boolean parseBoolean(String value, int lineNumber) {
        if ("1".equals(value)) {
            return true;
        }
        if ("0".equals(value)) {
            return false;
        }
        throw new IllegalArgumentException(
                "Fila " + lineNumber + ": valor binario invalido " + value);
    }
}
