package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.TtlCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class TtlCommandHandler implements CommandHandler<TtlCommand> {

    @Override
    public String getCommandName() {
        return "TTL";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        TtlCommand cmd = (TtlCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("TTL requires key");
        }
        if (!database.exists(key)) {
            return -2L;
        }
        long ttlMillis = database.ttlMillis(key);
        if (ttlMillis == -1) return -1L;
        return ttlMillis / 1000;
    }
}
