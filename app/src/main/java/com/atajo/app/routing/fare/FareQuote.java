package com.atajo.app.routing.fare;

/**
 * Tarifa de un abordaje.
 *
 * <p>{@code amount} es el importe visible. {@code rankingAmount} es el importe
 * usado para comparar rutas y solo existe cuando {@code comparable} es true.
 * Una tarifa sin límite superior justificable queda como no comparable y no
 * inventa un importe.</p>
 */
public final class FareQuote {

    private final Double amount;
    private final Double rankingAmount;
    private final boolean comparable;
    private final FareStatus status;
    private final String condition;

    public FareQuote(Double amount, Double rankingAmount, boolean comparable,
                     FareStatus status, String condition) {
        if (status == null) {
            throw new IllegalArgumentException("status no puede ser null");
        }
        if (comparable && rankingAmount == null) {
            throw new IllegalArgumentException("Una tarifa comparable debe tener rankingAmount");
        }
        if (comparable && amount == null) {
            throw new IllegalArgumentException("Una tarifa comparable debe tener amount");
        }
        if (!comparable && rankingAmount != null) {
            throw new IllegalArgumentException("Una tarifa no comparable no debe tener rankingAmount");
        }
        this.amount = amount;
        this.rankingAmount = rankingAmount;
        this.comparable = comparable;
        this.status = status;
        this.condition = condition != null ? condition : "";
    }

    public static FareQuote free() {
        return new FareQuote(0.0, 0.0, true, FareStatus.FREE, "");
    }

    public static FareQuote free(String condition) {
        return new FareQuote(0.0, 0.0, true, FareStatus.FREE, condition);
    }

    public static FareQuote continuation() {
        return new FareQuote(0.0, 0.0, true, FareStatus.FREE,
                "Continuación de la misma línea");
    }

    public static FareQuote referential(double amount, String condition) {
        return new FareQuote(amount, amount, true, FareStatus.REFERENCIAL, condition);
    }

    public static FareQuote preferential(double amount, String condition) {
        return new FareQuote(amount, amount, true, FareStatus.PREFERENCIAL, condition);
    }

    /**
     * Tarifa estimada con un límite superior justificable. Se muestra la
     * referencia y se compara con el límite superior.
     */
    public static FareQuote estimated(double referenceAmount, double upperBound,
                                      String condition) {
        if (upperBound < referenceAmount) {
            throw new IllegalArgumentException("El límite superior no puede ser menor que la referencia");
        }
        return new FareQuote(referenceAmount, upperBound, true, FareStatus.ESTIMADO, condition);
    }

    /**
     * Tarifa sin importe justificable: no es comparable y no inventa un monto.
     */
    public static FareQuote unavailable(String condition) {
        return new FareQuote(null, null, false, FareStatus.ESTIMADO, condition);
    }

    /** Importe visible; puede ser null si no hay referencia. */
    public Double getAmount() {
        return amount;
    }

    /** Importe de comparacion; null cuando no es comparable. */
    public Double getRankingAmount() {
        return rankingAmount;
    }

    public boolean isComparable() {
        return comparable;
    }

    public FareStatus getStatus() {
        return status;
    }

    public String getCondition() {
        return condition;
    }
}
