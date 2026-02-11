package com.sabya.myredis.application.command;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;

public interface CommandHandler<T extends Command> {

    String getCommandName();

    Object handle(Command command, Database database, ClientConnection client);
}
