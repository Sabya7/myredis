package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class DiscardCommandHandler implements CommandHandler<Command> {

    @Override
    public String getCommandName() {
        return "DISCARD";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        if (client == null) {
            throw new IllegalStateException("DISCARD requires client context");
        }
        client.clearTransaction();
        return "OK";
    }
}
