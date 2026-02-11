package com.sabya.myredis.infrastructure.persistence;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.infrastructure.protocol.RespSerializer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class AofWriter {

    private final Path filepath;
    private final RespSerializer serializer;
    private final String fsyncPolicy;
    private OutputStream outputStream;
    private Writer writer;
    private boolean open;

    public AofWriter(Path filepath, RespSerializer serializer, String fsyncPolicy) {
        this.filepath = filepath;
        this.serializer = serializer;
        this.fsyncPolicy = fsyncPolicy == null ? "everysec" : fsyncPolicy;
    }

    public void open() throws IOException {
        if (open) return;
        FileOutputStream fos = new FileOutputStream(filepath.toFile(), true);
        outputStream = fos;
        writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
        open = true;
    }

    public void appendCommand(Command command) throws IOException {
        if (!open) open();
        List<String> array = new ArrayList<>();
        array.add(command.getName());
        array.addAll(command.getArgs());
        String line = serializer.serialize(array);
        writer.write(line);
        writer.flush();
        if ("always".equals(fsyncPolicy) && outputStream instanceof FileOutputStream fos) {
            fos.getChannel().force(false);
        }
    }

    public void close() throws IOException {
        if (writer != null) {
            writer.flush();
            writer.close();
        }
        if (outputStream != null) {
            outputStream.close();
        }
        writer = null;
        outputStream = null;
        open = false;
    }
}
