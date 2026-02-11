package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.BgsaveCommand;
import com.sabya.myredis.application.service.SnapshotService;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class BgsaveCommandHandler implements CommandHandler<BgsaveCommand> {

    private final SnapshotService snapshotService;

    public BgsaveCommandHandler(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @Override
    public String getCommandName() {
        return "BGSAVE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        return snapshotService.bgsave();
    }
}
