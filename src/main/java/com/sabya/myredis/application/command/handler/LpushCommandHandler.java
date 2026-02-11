package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.LpushCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.list.InMemoryListRepository;
import com.sabya.myredis.domain.list.ListRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LpushCommandHandler implements CommandHandler<LpushCommand> {

    @Override
    public String getCommandName() {
        return "LPUSH";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        LpushCommand cmd = (LpushCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("LPUSH requires key");
        }
        ListRepository repo = new InMemoryListRepository(database);
        List<String> elements = cmd.getElements();
        repo.lpush(key, elements.toArray(new String[0]));
        return repo.llen(key);
    }
}
