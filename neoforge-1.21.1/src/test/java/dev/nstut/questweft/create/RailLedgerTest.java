package dev.nstut.questweft.create;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RailLedgerTest {
    private final UUID train = UUID.randomUUID();
    private final RailLedger.Endpoint source = new RailLedger.Endpoint(UUID.randomUUID(), "origin");
    private final RailLedger.Endpoint destination = new RailLedger.Endpoint(UUID.randomUUID(), "destination");
    private final RailLedger<StringBuilder> ledger = new RailLedger<>();
    private final StringBuilder parcel = new StringBuilder("bread");

    @Test void onlyExplicitLiteralOrderAddressesCanConsumeFreight() {
        String order = "questweft:foundry_2-b";
        assertTrue(RailLedger.orderAddress(order, order));
        for (String unsafe : new String[]{"*", "questweft:", "questweft:*", "questweft:out?", "foundry",
                "questweft:a b", "questweft:Upper", "questweft:" + "a".repeat(33), null}) {
            assertFalse(RailLedger.orderAddress(unsafe, unsafe));
            assertFalse(RailLedger.orderAddress(unsafe, order));
            assertFalse(RailLedger.orderAddress(order, unsafe));
        }
        assertFalse(RailLedger.orderAddress(order, "questweft:other"));
    }

    private void load() {
        ledger.dispatched(3, train, source, parcel, new StringBuilder(parcel));
    }

    private boolean receive(UUID id, RailLedger.Endpoint end, StringBuilder actual) {
        return ledger.received(3, id, end, actual, (a, b) -> a.toString().contentEquals(b));
    }

    @Test void travelInEitherDirectionProducesExactlyOneReceipt() {
        for (double distance : new double[]{-12, 45}) {
            load();
            ledger.travelled(distance);
            assertFalse(ledger.received(2, train, destination, parcel, (a, b) -> true));
            assertTrue(receive(train, destination, parcel));
            assertFalse(receive(train, destination, parcel));
            assertTrue(ledger.empty());
        }
    }

    @Test void priorTravelAndInvalidDistancesAreIgnored() {
        ledger.travelled(300);
        load();
        for (double distance : new double[]{0, 1e-9, Double.NaN, Double.POSITIVE_INFINITY}) ledger.travelled(distance);
        assertFalse(receive(train, destination, parcel));
        ledger.travelled(10);
        assertFalse(receive(train, destination, parcel));
    }

    @Test void stationOrPostboxReuseCannotReceive() {
        for (var end : new RailLedger.Endpoint[]{new RailLedger.Endpoint(source.station(), "other"),
                new RailLedger.Endpoint(destination.station(), source.postbox())}) {
            load();
            ledger.travelled(20);
            assertFalse(receive(train, end, parcel));
        }
    }

    @Test void trainChangesCopiesAndContentChangesInvalidateProof() {
        load();
        ledger.travelled(2);
        assertFalse(receive(UUID.randomUUID(), destination, parcel));
        load();
        ledger.travelled(3);
        assertFalse(receive(train, destination, new StringBuilder(parcel)));
        load();
        ledger.travelled(4);
        parcel.append(" and iron");
        assertFalse(receive(train, destination, parcel));
    }

    @Test void reloadingSameSlotStartsNewTrip() {
        load();
        ledger.travelled(8);
        load();
        assertFalse(receive(train, destination, parcel));
    }
}
