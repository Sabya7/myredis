package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.EvalCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class EvalCommandHandler implements CommandHandler<EvalCommand> {

    @Override
    public String getCommandName() {
        return "EVAL";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        throw new UnsupportedOperationException("ERR Lua scripting is not implemented");
    }
}
