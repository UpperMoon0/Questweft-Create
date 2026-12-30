package dev.nstut.questweft.create;

final class Units {
    private Units() {}

    static long whole(double value) {
        return Double.isFinite(value) && value >= 0 && value < 0x1p63 ? (long) value : -1;
    }

    static long utilization(double stress, double capacity) {
        return capacity > 0 && Double.isFinite(capacity) ? whole(100 * stress / capacity) : -1;
    }

    static long boiler(int sizeLimit, int waterLimit, int activeHeat) {
        return Math.max(0, Math.min(sizeLimit, Math.min(waterLimit, activeHeat)));
    }
}
