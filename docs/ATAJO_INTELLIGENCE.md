# Atajo Intelligence — Fase 07.3

## 1. Propósito académico

Atajo Intelligence demuestra, dentro de la app Android nativa, el ciclo completo de un modelo de regresión lineal:

1. dataset local;
2. entrenamiento con una semilla fija;
3. parámetros aprendidos;
4. evaluación con métricas;
5. predicción integrada en el motor Dijkstra.

El objetivo es académico y visual. **No es un sistema entrenado con datos reales del transporte paceño.**

## 2. Aviso sobre el dataset

`app/src/main/assets/ml/travel_time_demo.csv` es un **dataset simulado**.

- No proviene de usuarios, operadores, GPS reales ni horarios oficiales.
- No representa tiempos reales de La Paz.
- No incluye tráfico, clima ni condiciones reales.
- Sirve exclusivamente para demostrar entrenamiento, evaluación y predicción.

La app muestra este aviso en la hoja de información del modelo.

## 3. Dataset

- 800 filas.
- 200 por modo: `WALK`, `TELEFERICO`, `MINIBUS`, `MICRO`.
- Semilla fija: `20261129`.
- Generador: `app/src/test/java/com/atajo/app/ml/SyntheticDatasetGenerator.java`.
- El CSV versionado se regenera de forma idéntica y una prueba lo compara byte a byte.

Columnas:

| Columna | Significado |
|---|---|
| `id` | identificador de la muestra |
| `distance_m` | distancia del tramo en metros |
| `mode` | modo de transporte |
| `boarding` | 1 si inicia un abordaje; 0 en continuación o caminata |
| `transfers_at_boarding` | transbordos acumulados al abordar, 0–3 |
| `peak` | hora pico simulada |
| `rain` | lluvia simulada; en runtime siempre es 0 |
| `duration_min` | duración objetivo |

### Coeficientes verdaderos del generador

Son parámetros de diseño de la demostración, no velocidades reales.

| Feature | Valor |
|---|---|
| `d_walk` | 13.9 min/km |
| `d_teleferico` | 4.2 min/km |
| `d_minibus` | 5.7 min/km |
| `d_micro` | 5.1 min/km |
| `boarding_teleferico` | 3.0 min |
| `boarding_minibus` | 2.5 min |
| `boarding_micro` | 2.0 min |
| `transbordos_k` | 2.5 min |
| `d_peak` | 1.5 min/km |
| `boarding_peak` | 1.0 min |
| `d_rain` | 1.0 min/km |

El generador añade ruido gaussiano (0.8 min) y un 2 % de atípicos.

## 4. Modelo

Regresión lineal con 11 features, sin intercepto global ni peatonal:

```
t = w1*d*I_WALK
  + w2*d*I_TEL
  + w3*d*I_MIN
  + w4*d*I_MIC
  + w5*B*I_TEL
  + w6*B*I_MIN
  + w7*B*I_MIC
  + w8*k
  + w9*d*peak
  + w10*B*peak
  + w11*d*rain
```

- `d` en kilómetros.
- `B = 1` solo si la arista inicia un abordaje.
- `k = min(transbordosRealesAlAbordar, 3)`.
- La caminata es proporcional a la distancia: no hay tiempo fijo por arista.
- Clamp de predicción: `[0, 180]` minutos.
- Distancia cero produce tiempo cero.
- El router conserva el número real de transbordos; el límite de 3 solo afecta a la feature del modelo.

### Entrenamiento

- Ridge con `lambda = 1e-3`.
- Ecuaciones normales y eliminación gaussiana con pivoteo parcial.
- Split 80/20 estratificado por `(modo, boarding)`.
- Entrenamiento: 640 filas. Evaluación: 160 filas.
- El entrenador recibe exclusivamente train.
- Métricas de train y test se reportan por separado.

## 5. Evaluación

Métricas de la ejecución actual con el dataset versionado:

| Conjunto | MAE | RMSE | R² |
|---|---:|---:|---:|
| Train | 0.949 min | 2.310 min | 0.9752 |
| Test | 1.058 min | 2.572 min | 0.9686 |
| Baseline media (test) | 10.096 min | 14.560 min | -0.0050 |
| Baseline heurística (test) | 5.297 min | 7.408 min | 0.7399 |

La heurística usa velocidad fija por modo, sin esperas de abordaje, transbordos ni hora pico.

### Guardas de activación

El modelo solo se activa si:

- todos los pesos son finitos;
- las pendientes de distancia son no negativas;
- el peso de transbordos es no negativo;
- R² de test ≥ 0.75;
- MAE mejora ≥ 20 % frente a la media;
- MAE mejora ≥ 10 % frente a la heurística.

Si falla una guarda, se usa el estimador de referencia del grafo y se registra el motivo.

## 6. Integración con Dijkstra

- El estado incluye nodo, último transporte, última línea, último vehículo, última ruta del vehículo y transbordos reales.
- `C_max = 1 + N * (1 + 2V + 2R_typed)` es la cota estructural de contextos; se calcula sobre el grafo real (incluidos los nodos virtuales de `RoutePlanner`).
- Antes de buscar se ejecuta un BFS de alcanzabilidad.
- FASTEST ordena por duración estimada, transbordos reales y desempate de costo.
- FEWEST_TRANSFERS ordena por transbordos reales, duración y desempate de costo.
- CHEAPEST usa dos fases: primero solo rutas comparables; si no hay, decide por duración y transbordos.
- Sin estimador se conserva el comportamiento de referencia.

## 7. Condiciones

- Hora pico simulada: lunes a viernes, 07:00–09:30 y 17:30–20:00, según el reloj del dispositivo.
- Lluvia: siempre `false`. No se consulta ninguna API meteorológica ni se simula conocer el clima actual.
- Las pruebas inyectan condiciones fijas.

## 8. Cómo regenerar el CSV

El generador vive en pruebas. Con las clases compiladas:

```
./gradlew :app:compileDebugUnitTestJavaWithJavac
```

Después, un `main` de prueba que llame a:

```
SyntheticDatasetGenerator.toCsv(SyntheticDatasetGenerator.generate(true))
```

y escriba el resultado en `app/src/main/assets/ml/travel_time_demo.csv`.

La prueba `SyntheticDatasetTest.csvVersionadoCoincideConElGenerador` verifica que el archivo versionado coincida exactamente con el generador.

## 9. Limitaciones

- El dataset es sintético; las métricas miden la recuperación del proceso generador, no la precisión en La Paz real.
- No hay datos reales de tráfico, clima, frecuencias ni horarios.
- La lluvia no se estima en runtime.
- El modelo es lineal; no captura relaciones no lineales del mundo real.
- `k` se limita a 3 para el modelo; los criterios usan el número real.
- Si una política de tarifas dependiera de estado externo (hora, usuario, saldo), el contexto del router tendría que ampliarse.
- El clamp registra predicciones fuera de rango, pero no corrige la causa.
- La cota estructural garantiza terminación y no exclusión de rutas óptimas bajo los invariantes documentados; no es una garantía de rendimiento máximo.
