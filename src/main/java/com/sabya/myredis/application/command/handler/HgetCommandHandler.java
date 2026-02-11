package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.HgetCommand;
import com.sabya.myredis.domain.hash.HashRepository;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.hash.InMemoryHashRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class HgetCommandHandler implements CommandHandler<HgetCommand> {

    @Override
    public String getCommandName() {
        return "HGET";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        HgetCommand cmd = (HgetCommand) command;
        String key = cmd.getKey();
        String field = cmd.getField();
        if (key == null || field == null) {
            throw new IllegalArgumentException("HGET requires key field");
        }
        HashRepository repo = new InMemoryHashRepository(database);
        return repo.hget(key, field).orElse(null);
    }
}
