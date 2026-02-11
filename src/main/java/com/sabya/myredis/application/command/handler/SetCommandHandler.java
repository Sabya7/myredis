package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SetCommand;
import com.sabya.myredis.domain.common.Expiration;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import com.sabya.myredis.domain.string.StringRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class SetCommandHandler implements CommandHandler<SetCommand> {

    @Override
    public String getCommandName() {
        return "SET";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        SetCommand setCommand = (SetCommand) command;
        return handleSet(setCommand, database);
    }

    private Object handleSet(SetCommand command, Database database) {
        String key = command.getKey();
        String value = command.getValue();
        if (key == null || value == null) {
            throw new IllegalArgumentException("SET requires key and value");
        }
        StringRepository repo = new InMemoryStringRepository(database);
        repo.set(key, value, Expiration.NONE);
        return "OK";
    }
}
