package com.atajo.app.routing.fare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.TransportType;

import org.junit.Test;

public class FarePolicyTest {

    private final FarePolicy general = new GeneralFarePolicy();
    private final FarePolicy student = new StudentFarePolicy();
    private static final RideContext UNKNOWN_CONTEXT = RideContext.unknown();

    @Test
    public void telefericoGeneralEsReferencial() {
        FareQuote first = general.boardingFare(TransportType.TELEFERICO, "tel-roja",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(3.00, first.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, first.getStatus());
        assertTrue(first.isComparable());
        assertEquals(first.getAmount(), first.getRankingAmount());

        FareQuote transfer = general.boardingFare(TransportType.TELEFERICO, "tel-celeste",
                UNKNOWN_CONTEXT, RideTransition.TRANSFER_DIRECT);
        assertEquals(2.00, transfer.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, transfer.getStatus());
    }

    @Test
    public void telefericoEstudiantilEsPreferencialConTarjeta() {
        FareQuote first = student.boardingFare(TransportType.TELEFERICO, "tel-roja",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(1.50, first.getAmount(), 1e-9);
        assertEquals(FareStatus.PREFERENCIAL, first.getStatus());
        assertTrue(first.getCondition().contains("Tarjeta Estudiantil"));

        FareQuote transfer = student.boardingFare(TransportType.TELEFERICO, "tel-celeste",
                UNKNOWN_CONTEXT, RideTransition.TRANSFER_DIRECT);
        assertEquals(1.00, transfer.getAmount(), 1e-9);
        assertEquals(FareStatus.PREFERENCIAL, transfer.getStatus());
    }

    @Test
    public void telefericoCaminataEntreEstacionesEsEstimado() {
        FareQuote generalQuote = general.boardingFare(TransportType.TELEFERICO, "tel-celeste",
                UNKNOWN_CONTEXT, RideTransition.TRANSFER_INDETERMINATE);
        assertEquals(2.00, generalQuote.getAmount(), 1e-9);
        assertEquals(3.00, generalQuote.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, generalQuote.getStatus());
        assertTrue(generalQuote.getCondition().toLowerCase().contains("integraci"));

        FareQuote studentQuote = student.boardingFare(TransportType.TELEFERICO, "tel-celeste",
                UNKNOWN_CONTEXT, RideTransition.TRANSFER_INDETERMINATE);
        assertEquals(1.00, studentQuote.getAmount(), 1e-9);
        assertEquals(1.50, studentQuote.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, studentQuote.getStatus());
        assertTrue(studentQuote.getCondition().contains("Tarjeta Estudiantil"));
    }

    @Test
    public void minibusCortoLargoYNoVerificado() {
        FareQuote shortGeneral = general.boardingFare(TransportType.MINIBUS, "mb-42",
                new RideContext(RideContext.Tramo.SHORT, RideContext.DayPeriod.UNKNOWN,
                        RideContext.PumaPayment.UNKNOWN), RideTransition.FIRST_BOARDING);
        assertEquals(3.00, shortGeneral.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, shortGeneral.getStatus());

        FareQuote longGeneral = general.boardingFare(TransportType.MINIBUS, "mb-42",
                new RideContext(RideContext.Tramo.LONG, RideContext.DayPeriod.UNKNOWN,
                        RideContext.PumaPayment.UNKNOWN), RideTransition.FIRST_BOARDING);
        assertEquals(3.50, longGeneral.getAmount(), 1e-9);

        FareQuote unknownGeneral = general.boardingFare(TransportType.MINIBUS, "mb-42",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(3.00, unknownGeneral.getAmount(), 1e-9);
        assertEquals(3.50, unknownGeneral.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, unknownGeneral.getStatus());
        assertTrue(unknownGeneral.isComparable());

        FareQuote unknownStudent = student.boardingFare(TransportType.MINIBUS, "mb-42",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(2.50, unknownStudent.getAmount(), 1e-9);
        assertEquals(3.00, unknownStudent.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, unknownStudent.getStatus());
    }

    @Test
    public void microDiurnoNocturnoYNoVerificado() {
        FareQuote dayGeneral = general.boardingFare(TransportType.MICRO, "micro-ch",
                new RideContext(RideContext.Tramo.UNKNOWN, RideContext.DayPeriod.DAY,
                        RideContext.PumaPayment.UNKNOWN), RideTransition.FIRST_BOARDING);
        assertEquals(2.50, dayGeneral.getAmount(), 1e-9);

        FareQuote nightGeneral = general.boardingFare(TransportType.MICRO, "micro-ch",
                new RideContext(RideContext.Tramo.UNKNOWN, RideContext.DayPeriod.NIGHT,
                        RideContext.PumaPayment.UNKNOWN), RideTransition.FIRST_BOARDING);
        assertEquals(2.80, nightGeneral.getAmount(), 1e-9);

        FareQuote unknownGeneral = general.boardingFare(TransportType.MICRO, "micro-ch",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(2.50, unknownGeneral.getAmount(), 1e-9);
        assertEquals(2.80, unknownGeneral.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, unknownGeneral.getStatus());

        // La tarifa estudiantil es la misma de día y de noche: no hay incertidumbre.
        FareQuote studentQuote = student.boardingFare(TransportType.MICRO, "micro-ch",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(1.80, studentQuote.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, studentQuote.getStatus());
        assertEquals(1.80, studentQuote.getRankingAmount(), 1e-9);
    }

    @Test
    public void minibusYMicroEstudiantilSonReferenciales() {
        FareQuote minibus = student.boardingFare(TransportType.MINIBUS, "mb-42",
                new RideContext(RideContext.Tramo.SHORT, RideContext.DayPeriod.UNKNOWN,
                        RideContext.PumaPayment.UNKNOWN), RideTransition.FIRST_BOARDING);
        assertEquals(FareStatus.REFERENCIAL, minibus.getStatus());
        assertTrue(minibus.getCondition().contains("estudiantil de referencia"));

        FareQuote micro = student.boardingFare(TransportType.MICRO, "micro-ch",
                UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
        assertEquals(FareStatus.REFERENCIAL, micro.getStatus());
        assertTrue(micro.getCondition().contains("estudiantil de referencia"));
    }

    @Test
    public void pumaKatariGeneralNoMezclaPagoConBeneficio() {
        FareQuote cash = general.pumaKatariFare(RideContext.PumaPayment.CASH);
        assertEquals(3.50, cash.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, cash.getStatus());

        FareQuote card = general.pumaKatariFare(RideContext.PumaPayment.CARD);
        assertEquals(3.00, card.getAmount(), 1e-9);
        assertEquals(FareStatus.REFERENCIAL, card.getStatus());
        assertTrue(card.getCondition().contains("tarjeta"));

        FareQuote university = general.pumaKatariFare(RideContext.PumaPayment.UNIVERSITY);
        assertNull(university.getAmount());
        assertFalse(university.isComparable());

        FareQuote unknown = general.pumaKatariFare(RideContext.PumaPayment.UNKNOWN);
        assertEquals(3.00, unknown.getAmount(), 1e-9);
        assertEquals(3.50, unknown.getRankingAmount(), 1e-9);
        assertEquals(FareStatus.ESTIMADO, unknown.getStatus());

        FareQuote transfer = general.pumaKatariTransferFare();
        assertEquals(0.80, transfer.getAmount(), 1e-9);
    }

    @Test
    public void pumaKatariUniversitarioEsPreferencial() {
        FareQuote university = student.pumaKatariFare(RideContext.PumaPayment.UNIVERSITY);
        assertEquals(2.60, university.getAmount(), 1e-9);
        assertEquals(FareStatus.PREFERENCIAL, university.getStatus());
        assertTrue(university.getCondition().contains("Tarjeta Inteligente"));

        FareQuote transfer = student.pumaKatariTransferFare();
        assertEquals(0.80, transfer.getAmount(), 1e-9);
        assertEquals(FareStatus.PREFERENCIAL, transfer.getStatus());

        // Para la modalidad estudiantil no se inventa un pago en efectivo.
        FareQuote cash = student.pumaKatariFare(RideContext.PumaPayment.CASH);
        assertNull(cash.getAmount());
        assertFalse(cash.isComparable());
    }

    @Test
    public void caminataEsGratisYCompatible() {
        for (FarePolicy policy : new FarePolicy[]{general, student}) {
            FareQuote quote = policy.boardingFare(TransportType.WALK, null,
                    UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING);
            assertEquals(0.0, quote.getAmount(), 1e-9);
            assertEquals(0.0, quote.getRankingAmount(), 1e-9);
            assertEquals(FareStatus.FREE, quote.getStatus());
            assertTrue(quote.isComparable());
        }
    }

    @Test
    public void continuacionNoCobra() {
        for (FarePolicy policy : new FarePolicy[]{general, student}) {
            FareQuote quote = policy.boardingFare(TransportType.MINIBUS, "mb-42",
                    UNKNOWN_CONTEXT, RideTransition.CONTINUATION);
            assertEquals(0.0, quote.getAmount(), 1e-9);
            assertEquals(FareStatus.FREE, quote.getStatus());
            assertTrue(quote.isComparable());
        }
    }

    @Test
    public void tarifaSinReferenciaNuncaEsCero() {
        FareQuote quote = student.pumaKatariFare(RideContext.PumaPayment.CARD);
        assertNull("Sin importe justificable el monto debe ser null", quote.getAmount());
        assertNull(quote.getRankingAmount());
        assertFalse(quote.isComparable());
        assertEquals(FareStatus.ESTIMADO, quote.getStatus());
        assertNotNull(quote.getCondition());
        assertNotEquals(Double.valueOf(0.0), quote.getAmount());
    }

    @Test
    public void invariantesDeComparabilidad() {
        FareQuote[] quotes = new FareQuote[]{
                general.boardingFare(TransportType.TELEFERICO, "tel-roja",
                        UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING),
                general.boardingFare(TransportType.MINIBUS, "mb-42",
                        UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING),
                general.boardingFare(TransportType.MICRO, "micro-ch",
                        UNKNOWN_CONTEXT, RideTransition.FIRST_BOARDING),
                student.boardingFare(TransportType.TELEFERICO, "tel-celeste",
                        UNKNOWN_CONTEXT, RideTransition.TRANSFER_INDETERMINATE),
                FareQuote.free(),
                student.pumaKatariFare(RideContext.PumaPayment.CARD),
                general.pumaKatariFare(RideContext.PumaPayment.UNIVERSITY)
        };
        for (FareQuote quote : quotes) {
            if (quote.isComparable()) {
                assertNotNull("Una tarifa comparable necesita rankingAmount",
                        quote.getRankingAmount());
                assertNotNull("Una tarifa comparable necesita amount", quote.getAmount());
                assertTrue("El ranking no puede ser menor que el importe mostrado",
                        quote.getRankingAmount() >= quote.getAmount());
            } else {
                assertNull("Una tarifa no comparable no debe tener rankingAmount",
                        quote.getRankingAmount());
            }
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void quoteComparableSinRankingEsInvalida() {
        new FareQuote(1.0, null, true, FareStatus.REFERENCIAL, "");
    }

    @Test(expected = IllegalArgumentException.class)
    public void quoteNoComparableConRankingEsInvalida() {
        new FareQuote(1.0, 2.0, false, FareStatus.ESTIMADO, "");
    }
}
