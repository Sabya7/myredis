package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import com.sabya.myredis.domain.string.StringRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IncrCommandHandler implements CommandHandler<com.sabya.myredis.application.command.command.Command> {

    @Override
    public String getCommandName() {
        return "INCR";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        List<String> args = command.getArgs();
        if (args.isEmpty()) {
            throw new IllegalArgumentException("INCR requires key");
        }
        String key = args.get(0);
        StringRepository repo = new InMemoryStringRepository(database);
        try {
            return repo.increment(key, 1);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("ERR value is not an integer or out of range");
        }
    }
}
