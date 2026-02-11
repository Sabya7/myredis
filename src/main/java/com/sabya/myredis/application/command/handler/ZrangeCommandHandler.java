package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.ZrangeCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.sortedset.InMemorySortedSetRepository;
import com.sabya.myredis.domain.sortedset.SortedSetRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ZrangeCommandHandler implements CommandHandler<ZrangeCommand> {

    @Override
    public String getCommandName() {
        return "ZRANGE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        ZrangeCommand cmd = (ZrangeCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("ZRANGE requires key");
        }
        try {
            int start = cmd.getStart();
            int end = cmd.getEnd();
            SortedSetRepository repo = new InMemorySortedSetRepository(database);
            return repo.zrange(key, start, end);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ERR value is not an integer or out of range");
        }
    }
}
