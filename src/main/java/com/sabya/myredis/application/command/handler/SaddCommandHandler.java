package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SaddCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.set.InMemorySetRepository;
import com.sabya.myredis.domain.set.SetRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SaddCommandHandler implements CommandHandler<SaddCommand> {

    @Override
    public String getCommandName() {
        return "SADD";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        SaddCommand cmd = (SaddCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("SADD requires key");
        }
        SetRepository repo = new InMemorySetRepository(database);
        List<String> members = cmd.getMembers();
        return repo.sadd(key, members.toArray(new String[0]));
    }
}
