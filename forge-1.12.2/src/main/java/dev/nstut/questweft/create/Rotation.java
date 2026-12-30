package dev.nstut.questweft.create;

final class Rotation {
    static long rpm(float speed, int direction) {
        if (!Float.isFinite(speed)) return -1;
        return direction != 0 && direction * speed < 0 ? 0 : stress(speed, 1);
    }

    static long stress(float speed, float multiplier) {
        float units = Math.abs(speed) * multiplier;
        return Float.isFinite(units) && units >= 0 && units < 0x1p63 ? (long)units : -1;
    }
}
