package com.atajo.app.routing.fare;

/**
 * Relacion entre el abordaje anterior y el nuevo. Permite distinguir una
 * continuacion, un transbordo directo, una caminata entre estaciones
 * (integracion incierta) y un primer abordaje.
 */
public enum RideTransition {
    CONTINUATION,
    FIRST_BOARDING,
    TRANSFER_DIRECT,
    TRANSFER_INDETERMINATE
}
