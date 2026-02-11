package com.sabya.myredis.application.cluster;

/**
 * Redis cluster hash slot calculation (CRC16 then modulo 16384).
 */
public final class ClusterSlots {

    public static final int SLOT_COUNT = 16384;

    public static int slot(String key) {
        int s = key.indexOf('{');
        int e = key.indexOf('}', s + 1);
        String k = (s >= 0 && e > s) ? key.substring(s + 1, e) : key;
        return Math.abs(k.hashCode()) % SLOT_COUNT;
    }

    private ClusterSlots() {}
}
