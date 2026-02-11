package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandDispatcher;
import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.service.WatchService;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ExecCommandHandler implements CommandHandler<Command> {

    private final CommandDispatcher dispatcher;
    private final WatchService watchService;

    public ExecCommandHandler(@Lazy CommandDispatcher dispatcher, WatchService watchService) {
        this.dispatcher = dispatcher;
        this.watchService = watchService;
    }

    @Override
    public String getCommandName() {
        return "EXEC";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        if (client == null) {
            throw new IllegalStateException("EXEC requires client context");
        }
        if (client.isDirty()) {
            watchService.unwatch(client);
            client.clearTransaction();
            return null;
        }
        List<Object> results = new ArrayList<>();
        for (Command queued : client.getQueuedCommands()) {
            try {
                Object result = dispatcher.dispatch(queued, database, null);
                results.add(result);
            } catch (Exception e) {
                results.add(e);
            }
        }
        watchService.unwatch(client);
        client.clearTransaction();
        return results;
    }
}
