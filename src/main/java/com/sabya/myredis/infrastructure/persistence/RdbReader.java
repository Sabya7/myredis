package com.sabya.myredis.infrastructure.persistence;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.hash.HashValue;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.ListValue;
import com.sabya.myredis.domain.set.SetValue;
import com.sabya.myredis.domain.sortedset.SortedSetValue;
import com.sabya.myredis.domain.string.StringValue;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.sabya.myredis.infrastructure.persistence.RdbFormat.*;

public class RdbReader {

    public Database[] readSnapshot(String filepath) throws IOException {
        File f = new File(filepath);
        if (!f.exists()) return new Database[0];
        List<Database> databases = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f.toPath())))) {
            byte[] magic = new byte[MAGIC.length];
            in.readFully(magic);
            if (!java.util.Arrays.equals(magic, MAGIC)) {
                throw new IOException("Invalid RDB magic");
            }
            int version = in.readInt();
            if (version != VERSION) {
                throw new IOException("Unsupported RDB version: " + version);
            }
            int numDbs = in.readUnsignedShort();
            for (int d = 0; d < numDbs; d++) {
                int tag = in.readUnsignedByte();
                if (tag != (DB_SELECT & 0xFF)) throw new IOException("Expected DB_SELECT");
                int dbIndex = in.readUnsignedByte();
                while (databases.size() <= dbIndex) {
                    databases.add(new Database());
                }
                Database db = databases.get(dbIndex);
                int keyCount = in.readInt();
                for (int k = 0; k < keyCount; k++) {
                    int expTag = in.readUnsignedByte();
                    Long exp = null;
                    if (expTag == (EXPIRY_MS & 0xFF)) {
                        exp = in.readLong();
                        expTag = in.readUnsignedByte();
                    }
                    int klen = in.readInt();
                    String key = new String(in.readNBytes(klen), StandardCharsets.UTF_8);
                    Value val = readValue(in, (byte) expTag);
                    db.put(key, val);
                    if (exp != null) db.expire(key, exp);
                }
            }
            if (in.available() >= 8) in.readLong();
        }
        if (databases.isEmpty()) {
            databases.add(new Database());
        }
        return databases.toArray(new Database[0]);
    }

    private Value readValue(DataInputStream in, byte type) throws IOException {
        return switch (type) {
            case TYPE_STRING -> {
                int len = in.readInt();
                String s = new String(in.readNBytes(len), StandardCharsets.UTF_8);
                yield new StringValue(s);
            }
            case TYPE_LIST -> {
                int count = in.readInt();
                ListValue list = new ListValue();
                for (int i = 0; i < count; i++) {
                    int len = in.readInt();
                    list.addLast(new String(in.readNBytes(len), StandardCharsets.UTF_8));
                }
                yield list;
            }
            case TYPE_HASH -> {
                int count = in.readInt();
                HashValue h = new HashValue();
                for (int i = 0; i < count; i++) {
                    String field = readLenString(in);
                    String value = readLenString(in);
                    h.put(field, value);
                }
                yield h;
            }
            case TYPE_SET -> {
                int count = in.readInt();
                SetValue set = new SetValue();
                for (int i = 0; i < count; i++) {
                    set.add(readLenString(in));
                }
                yield set;
            }
            case TYPE_SORTED_SET -> {
                int count = in.readInt();
                SortedSetValue z = new SortedSetValue();
                for (int i = 0; i < count; i++) {
                    double score = in.readDouble();
                    String member = readLenString(in);
                    z.add(member, score);
                }
                yield z;
            }
            default -> throw new IOException("Unknown value type: " + type);
        };
    }

    private String readLenString(DataInputStream in) throws IOException {
        int len = in.readInt();
        return new String(in.readNBytes(len), StandardCharsets.UTF_8);
    }
}
