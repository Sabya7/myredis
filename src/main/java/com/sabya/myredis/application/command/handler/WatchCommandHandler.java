package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.WatchCommand;
import com.sabya.myredis.application.service.WatchService;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
public class WatchCommandHandler implements CommandHandler<WatchCommand> {

    private final WatchService watchService;

    public WatchCommandHandler(WatchService watchService) {
        this.watchService = watchService;
    }

    @Override
    public String getCommandName() {
        return "WATCH";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        if (client == null) {
            throw new IllegalStateException("WATCH requires client context");
        }
        WatchCommand cmd = (WatchCommand) command;
        Set<String> keys = new HashSet<>(cmd.getKeys());
        watchService.watch(client, keys);
        return "OK";
    }
}
