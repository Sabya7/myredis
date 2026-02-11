package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SaveCommand;
import com.sabya.myredis.application.service.SnapshotService;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class SaveCommandHandler implements CommandHandler<SaveCommand> {

    private final SnapshotService snapshotService;

    public SaveCommandHandler(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @Override
    public String getCommandName() {
        return "SAVE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        try {
            snapshotService.save();
            return "OK";
        } catch (IllegalStateException e) {
            throw new IllegalStateException("Background save already in progress");
        } catch (Exception e) {
            throw new RuntimeException("SAVE failed: " + e.getMessage());
        }
    }
}
