package com.atajo.app.routing.fare;

public final class FarePolicies {

    private FarePolicies() {
    }

    public static FarePolicy forType(FareType type) {
        if (type == FareType.GENERAL) {
            return new GeneralFarePolicy();
        }
        return new StudentFarePolicy();
    }
}
