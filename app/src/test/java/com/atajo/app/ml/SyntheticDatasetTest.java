package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.TransportType;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class SyntheticDatasetTest {

    private static String readAsset(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            file = new File("app/" + path);
        }
        assertTrue("No se encontro " + path, file.exists());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void datasetVersionadoTieneOchocientasFilas() {
        TravelTimeDataset dataset = TravelTimeDatasetParser.parse(
                readAssetQuietly("src/main/assets/ml/travel_time_demo.csv"));
        assertEquals(800, dataset.size());

        int walk = 0;
        int teleferico = 0;
        int minibus = 0;
        int micro = 0;
        for (TravelTimeSample sample : dataset.getSamples()) {
            switch (sample.getMode()) {
                case WALK:
                    walk++;
                    break;
                case TELEFERICO:
                    teleferico++;
                    break;
                case MINIBUS:
                    minibus++;
                    break;
                case MICRO:
                    micro++;
                    break;
                default:
                    break;
            }
        }
        assertEquals(200, walk);
        assertEquals(200, teleferico);
        assertEquals(200, minibus);
        assertEquals(200, micro);
    }

    @Test
    public void datasetEstaEtiquetadoComoSimuladoYNoReal() {
        String csv = readAssetQuietly("src/main/assets/ml/travel_time_demo.csv");
        assertTrue(csv.contains("DATASET SIMULADO"));
        assertTrue(csv.contains("NO representa tiempos reales"));
        assertTrue(csv.contains("Uso exclusivo"));
        assertTrue(csv.contains(TravelTimeDatasetParser.HEADER));
    }

    @Test
    public void regeneracionEsIdenticaPorSemilla() {
        TravelTimeDataset first = SyntheticDatasetGenerator.generate(true);
        TravelTimeDataset second = SyntheticDatasetGenerator.generate(true);
        assertEquals(SyntheticDatasetGenerator.toCsv(first),
                SyntheticDatasetGenerator.toCsv(second));
    }

    @Test
    public void csvVersionadoCoincideConElGenerador() {
        TravelTimeDataset generated = SyntheticDatasetGenerator.generate(true);
        assertEquals(SyntheticDatasetGenerator.toCsv(generated),
                readAssetQuietly("src/main/assets/ml/travel_time_demo.csv"));
    }

    @Test
    public void elGeneradorNoInventaModosNiTransbordosInvalidos() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(true);
        for (TravelTimeSample sample : dataset.getSamples()) {
            if (sample.getMode() == TransportType.WALK) {
                assertEquals(0, sample.getTransfersAtBoarding());
                assertTrue(!sample.isBoarding());
            }
            assertTrue(sample.getTransfersAtBoarding() >= 0);
            assertTrue(sample.getTransfersAtBoarding() <= 3);
            assertTrue(sample.getDurationMinutes() > 0);
        }
    }

    private static String readAssetQuietly(String path) {
        try {
            return readAsset(path);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
