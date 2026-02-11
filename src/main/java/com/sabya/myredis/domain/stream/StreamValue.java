package com.sabya.myredis.domain.stream;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Minimal stream: list of entries with id (timestamp-sequence). */
public class StreamValue {

    private final List<StreamEntry> entries = new ArrayList<>();
    private final AtomicLong sequence = new AtomicLong(0);

    public String add(java.util.Map<String, String> fields) {
        long ts = System.currentTimeMillis();
        long seq = sequence.incrementAndGet();
        String id = ts + "-" + seq;
        entries.add(new StreamEntry(id, fields));
        return id;
    }

    public List<StreamEntry> readFrom(String startId) {
        if ("0".equals(startId) || "$".equals(startId)) {
            return List.copyOf(entries);
        }
        int from = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id().compareTo(startId) > 0) {
                from = i;
                break;
            }
            from = i + 1;
        }
        return from < entries.size() ? List.copyOf(entries.subList(from, entries.size())) : List.of();
    }

    public record StreamEntry(String id, java.util.Map<String, String> fields) {}
}
