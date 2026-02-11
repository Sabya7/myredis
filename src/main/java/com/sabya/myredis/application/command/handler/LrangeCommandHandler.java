package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.LrangeCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.InMemoryListRepository;
import com.sabya.myredis.domain.list.ListRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LrangeCommandHandler implements CommandHandler<LrangeCommand> {

    @Override
    public String getCommandName() {
        return "LRANGE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        LrangeCommand cmd = (LrangeCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("LRANGE requires key");
        }
        try {
            int start = cmd.getStart();
            int end = cmd.getEnd();
            ListRepository repo = new InMemoryListRepository(database);
            return repo.lrange(key, start, end);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ERR value is not an integer or out of range");
        }
    }
}
