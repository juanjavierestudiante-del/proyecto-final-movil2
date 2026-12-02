package com.atajo.app.routing.time;

/**
 * Contexto de una arista para el estimador de tiempos.
 *
 * <p>{@code boarding} indica si la arista inicia un abordaje (o reabordaje) y
 * por tanto paga una espera. Las continuaciones de la misma linea y las
 * caminatas no pagan esa espera.</p>
 *
 * <p>{@code transfersAtBoarding} es el numero real de transbordos acumulados
 * al abordar, incluido el abordaje actual cuando corresponde. El estimador
 * puede limitar ese valor para su modelo, pero el router conserva siempre el
 * numero real en su estado.</p>
 */
public final class BoardingContext {

    private final boolean boarding;
    private final int transfersAtBoarding;

    public BoardingContext(boolean boarding, int transfersAtBoarding) {
        this.boarding = boarding;
        this.transfersAtBoarding = Math.max(0, transfersAtBoarding);
    }

    public boolean isBoarding() {
        return boarding;
    }

    public int getTransfersAtBoarding() {
        return transfersAtBoarding;
    }

    public static BoardingContext continuation() {
        return new BoardingContext(false, 0);
    }
}
