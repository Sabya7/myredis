package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class MultiCommandHandler implements CommandHandler<Command> {

    @Override
    public String getCommandName() {
        return "MULTI";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        if (client == null) {
            throw new IllegalStateException("MULTI requires client context");
        }
        client.setTransactionMode(true);
        return "OK";
    }
}
