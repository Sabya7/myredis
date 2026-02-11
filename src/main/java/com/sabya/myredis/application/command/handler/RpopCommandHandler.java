package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.RpopCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.InMemoryListRepository;
import com.sabya.myredis.domain.list.ListRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class RpopCommandHandler implements CommandHandler<RpopCommand> {

    @Override
    public String getCommandName() {
        return "RPOP";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        RpopCommand cmd = (RpopCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("RPOP requires key");
        }
        ListRepository repo = new InMemoryListRepository(database);
        Optional<String> value = repo.rpop(key);
        return value.orElse(null);
    }
}
