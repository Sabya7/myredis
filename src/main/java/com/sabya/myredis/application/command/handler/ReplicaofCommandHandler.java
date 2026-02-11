package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.ReplicaofCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class ReplicaofCommandHandler implements CommandHandler<ReplicaofCommand> {

    @Override
    public String getCommandName() {
        return "REPLICAOF";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        ReplicaofCommand cmd = (ReplicaofCommand) command;
        if ("NO".equalsIgnoreCase(cmd.getHost()) || "NO ONE".equalsIgnoreCase(cmd.getHost())) {
            return "OK";
        }
        return "OK";
    }
}
