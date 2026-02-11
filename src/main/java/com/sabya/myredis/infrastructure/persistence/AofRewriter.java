package com.sabya.myredis.infrastructure.persistence;

import com.sabya.myredis.application.command.command.*;
import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.infrastructure.protocol.RespSerializer;

import java.util.ArrayList;
import java.util.List;
import com.sabya.myredis.domain.hash.HashValue;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.ListValue;
import com.sabya.myredis.domain.set.SetValue;
import com.sabya.myredis.domain.sortedset.SortedSetValue;
import com.sabya.myredis.domain.string.StringValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

public class AofRewriter {

    private final Path filepath;
    private final RespSerializer serializer;

    public AofRewriter(Path filepath, RespSerializer serializer) {
        this.filepath = filepath;
        this.serializer = serializer;
    }

    public void rewrite(Database[] databases) throws IOException {
        Path temp = filepath.resolveSibling(filepath.getFileName() + ".rewrite");
        try (var out = Files.newBufferedWriter(temp)) {
            for (int dbIndex = 0; dbIndex < databases.length; dbIndex++) {
                Database db = databases[dbIndex];
                Map<String, Value> store = db.getStoreSnapshot();
                Map<String, Long> expires = db.getExpiresSnapshot();
                if (dbIndex > 0) {
                    writeCommand(out, new GenericCommand("SELECT", List.of(String.valueOf(dbIndex))));
                }
                for (Map.Entry<String, Value> e : store.entrySet()) {
                    String key = e.getKey();
                    Value val = e.getValue();
                    Long exp = expires.get(key);
                    writeMinimalCommand(out, key, val);
                    if (exp != null) {
                        writeCommand(out, new ExpireCommand(List.of(key, String.valueOf(exp / 1000))));
                    }
                }
            }
        }
        Files.move(temp, filepath, StandardCopyOption.REPLACE_EXISTING);
    }

    private void writeMinimalCommand(java.io.Writer out, String key, Value val) throws IOException {
        switch (val.getType()) {
            case STRING -> writeCommand(out, new SetCommand(key, ((StringValue) val).data()));
            case LIST -> {
                ListValue list = (ListValue) val;
                for (int i = list.size() - 1; i >= 0; i--) {
                    writeCommand(out, new LpushCommand(List.of(key, list.get(i))));
                }
            }
            case HASH -> {
                HashValue h = (HashValue) val;
                for (Map.Entry<String, String> entry : h.getAll().entrySet()) {
                    writeCommand(out, new HsetCommand(List.of(key, entry.getKey(), entry.getValue())));
                }
            }
            case SET -> {
                SetValue set = (SetValue) val;
                List<String> saddArgs = new ArrayList<>();
                saddArgs.add(key);
                saddArgs.addAll(set.getAll());
                writeCommand(out, new SaddCommand(saddArgs));
            }
            case SORTED_SET -> {
                SortedSetValue z = (SortedSetValue) val;
                for (String member : z.getRange(0, -1)) {
                    writeCommand(out, new ZaddCommand(List.of(key, String.valueOf(z.getScore(member)), member)));
                }
            }
        }
    }

    private void writeCommand(java.io.Writer out, Command cmd) throws IOException {
        var list = new java.util.ArrayList<String>();
        list.add(cmd.getName());
        list.addAll(cmd.getArgs());
        out.write(serializer.serialize(list));
    }
}
