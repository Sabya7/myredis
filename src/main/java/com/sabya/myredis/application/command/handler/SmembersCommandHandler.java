package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SmembersCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.set.InMemorySetRepository;
import com.sabya.myredis.domain.set.SetRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SmembersCommandHandler implements CommandHandler<SmembersCommand> {

    @Override
    public String getCommandName() {
        return "SMEMBERS";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        SmembersCommand cmd = (SmembersCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("SMEMBERS requires key");
        }
        SetRepository repo = new InMemorySetRepository(database);
        return new ArrayList<>(repo.smembers(key));
    }
}
