package com.sabya.myredis.infrastructure.persistence;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;
import com.sabya.myredis.domain.hash.HashValue;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.ListValue;
import com.sabya.myredis.domain.set.SetValue;
import com.sabya.myredis.domain.sortedset.SortedSetValue;
import com.sabya.myredis.domain.string.StringValue;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;

import static com.sabya.myredis.infrastructure.persistence.RdbFormat.*;

public class RdbWriter {

    public void writeSnapshot(Database[] databases, String filepath) throws IOException {
        File target = new File(filepath);
        File temp = new File(filepath + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp.toPath())))) {
            out.write(MAGIC);
            out.writeInt(VERSION);
            out.writeShort(databases.length);
            for (int dbIndex = 0; dbIndex < databases.length; dbIndex++) {
                Database db = databases[dbIndex];
                Map<String, Value> store = db.getStoreSnapshot();
                Map<String, Long> expires = db.getExpiresSnapshot();
                out.writeByte(DB_SELECT & 0xFF);
                out.writeByte(dbIndex & 0xFF);
                out.writeInt(store.size());
                for (Map.Entry<String, Value> e : store.entrySet()) {
                    String key = e.getKey();
                    Value val = e.getValue();
                    Long exp = expires.get(key);
                    if (exp != null) {
                        out.writeByte(EXPIRY_MS & 0xFF);
                        out.writeLong(exp);
                    }
                    writeValue(out, key, val);
                }
            }
            out.writeLong(0); // checksum placeholder
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private void writeValue(DataOutputStream out, String key, Value val) throws IOException {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        out.writeByte(val.getType().ordinal());
        out.writeInt(keyBytes.length);
        out.write(keyBytes);
        switch (val.getType()) {
            case STRING -> {
                String s = ((StringValue) val).data();
                byte[] vb = (s != null ? s : "").getBytes(StandardCharsets.UTF_8);
                out.writeInt(vb.length);
                out.write(vb);
            }
            case LIST -> {
                ListValue list = (ListValue) val;
                out.writeInt(list.size());
                for (int i = 0; i < list.size(); i++) {
                    byte[] b = list.get(i).getBytes(StandardCharsets.UTF_8);
                    out.writeInt(b.length);
                    out.write(b);
                }
            }
            case HASH -> {
                HashValue h = (HashValue) val;
                Map<String, String> map = h.getAll();
                out.writeInt(map.size());
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    writeLenBytes(out, entry.getKey());
                    writeLenBytes(out, entry.getValue());
                }
            }
            case SET -> {
                SetValue set = (SetValue) val;
                out.writeInt(set.size());
                for (String m : set.getAll()) {
                    writeLenBytes(out, m);
                }
            }
            case SORTED_SET -> {
                SortedSetValue z = (SortedSetValue) val;
                int size = z.size();
                out.writeInt(size);
                for (String member : z.getRange(0, -1)) {
                    out.writeDouble(z.getScore(member));
                    writeLenBytes(out, member);
                }
            }
        }
    }

    private void writeLenBytes(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
    }
}
