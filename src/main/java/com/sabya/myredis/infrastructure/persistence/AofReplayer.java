package com.sabya.myredis.infrastructure.persistence;

import com.sabya.myredis.application.command.CommandDispatcher;
import com.sabya.myredis.application.command.CommandFactory;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.keyspace.KeyspaceManager;
import com.sabya.myredis.infrastructure.protocol.RespParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class AofReplayer {

    private final RespParser parser;
    private final CommandDispatcher commandDispatcher;

    public AofReplayer(RespParser parser, CommandDispatcher commandDispatcher) {
        this.parser = parser;
        this.commandDispatcher = commandDispatcher;
    }

    public void replay(Path filepath, KeyspaceManager keyspaceManager) throws IOException {
        if (!Files.exists(filepath)) return;
        String content = Files.readString(filepath, StandardCharsets.UTF_8);
        Database db = keyspaceManager.getDatabase(0);
        int offset = 0;
        while (offset < content.length()) {
            Optional<RespParser.RespParseResult> result = parser.tryParseWithConsumed(content.substring(offset));
            if (result.isEmpty()) break;
            RespParser.RespParseResult r = result.get();
            Object value = r.value();
            if (value instanceof List<?> list && !list.isEmpty()) {
                String name = list.get(0).toString().toUpperCase();
                if (CommandFactory.isWriteCommand(name)) {
                    try {
                        Command cmd = CommandFactory.fromParsedArray(list);
                        commandDispatcher.dispatch(cmd, db);
                    } catch (IllegalArgumentException ignored) {
                        // skip unknown
                    }
                }
            }
            offset += r.consumed();
        }
    }
}
