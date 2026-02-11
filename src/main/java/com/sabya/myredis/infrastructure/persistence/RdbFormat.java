package com.sabya.myredis.infrastructure.persistence;

import java.nio.charset.StandardCharsets;

/**
 * Constants and helpers for the RDB snapshot binary format.
 * Format: REDIS + version (4 bytes) | [DB select | key-value* | end DB]* | checksum (8 bytes)
 */
public final class RdbFormat {

    public static final byte[] MAGIC = "REDIS".getBytes(StandardCharsets.US_ASCII);
    public static final int VERSION = 1;
    public static final byte DB_SELECT = (byte) 0xFE;
    public static final byte END_DB = (byte) 0xFF;
    public static final byte EXPIRY_MS = (byte) 0xFD;
    public static final byte TYPE_STRING = 0;
    public static final byte TYPE_LIST = 1;
    public static final byte TYPE_HASH = 2;
    public static final byte TYPE_SET = 3;
    public static final byte TYPE_SORTED_SET = 4;

    private RdbFormat() {}
}
