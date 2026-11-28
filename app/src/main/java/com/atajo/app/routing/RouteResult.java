package com.atajo.app.routing;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class RouteResult {
    private final OptimizationCriterion criterion;
    private final int totalDurationMinutes;
    private final double totalDistanceMeters;
    private final Double totalCost;
    private final Double comparisonCost;
    private final boolean comparable;
    private final int transfers;
    private final List<RouteSegment> segments;
    private final List<String> instructions;
    private final Set<TransportType> usedTransportTypes;

    public RouteResult(OptimizationCriterion criterion,
                       int totalDurationMinutes,
                       double totalDistanceMeters,
                       Double totalCost,
                       Double comparisonCost,
                       boolean comparable,
                       int transfers,
                       List<RouteSegment> segments,
                       List<String> instructions,
                       Set<TransportType> usedTransportTypes) {
        this.criterion = criterion;
        this.totalDurationMinutes = totalDurationMinutes;
        this.totalDistanceMeters = totalDistanceMeters;
        this.totalCost = totalCost;
        this.comparisonCost = comparisonCost;
        this.comparable = comparable;
        this.transfers = transfers;
        this.segments = segments != null ? Collections.unmodifiableList(segments) : Collections.emptyList();
        this.instructions = instructions != null ? Collections.unmodifiableList(instructions) : Collections.emptyList();
        this.usedTransportTypes = usedTransportTypes != null ? Collections.unmodifiableSet(usedTransportTypes) : Collections.emptySet();
    }

    public OptimizationCriterion getCriterion() {
        return criterion;
    }

    public int getTotalDurationMinutes() {
        return totalDurationMinutes;
    }

    public double getTotalDistanceMeters() {
        return totalDistanceMeters;
    }

    /** Importe visible total; null si alguna tarifa no tiene referencia. */
    public Double getTotalCost() {
        return totalCost;
    }

    /** Costo de comparacion; null cuando la ruta no es comparable. */
    public Double getComparisonCost() {
        return comparisonCost;
    }

    public boolean isComparable() {
        return comparable;
    }

    public int getTransfers() {
        return transfers;
    }

    public List<RouteSegment> getSegments() {
        return segments;
    }

    public List<String> getInstructions() {
        return instructions;
    }

    public Set<TransportType> getUsedTransportTypes() {
        return usedTransportTypes;
    }
}
