package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.HsetCommand;
import com.sabya.myredis.domain.hash.HashRepository;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.hash.InMemoryHashRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class HsetCommandHandler implements CommandHandler<HsetCommand> {

    @Override
    public String getCommandName() {
        return "HSET";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        HsetCommand cmd = (HsetCommand) command;
        String key = cmd.getKey();
        String field = cmd.getField();
        String value = cmd.getValue();
        if (key == null || field == null || value == null) {
            throw new IllegalArgumentException("HSET requires key field value");
        }
        HashRepository repo = new InMemoryHashRepository(database);
        return repo.hset(key, field, value);
    }
}
