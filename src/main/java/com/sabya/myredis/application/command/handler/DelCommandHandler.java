package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.DelCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import com.sabya.myredis.domain.string.StringRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class DelCommandHandler implements CommandHandler<DelCommand> {

    @Override
    public String getCommandName() {
        return "DEL";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        DelCommand delCommand = (DelCommand) command;
        return handleDel(delCommand, database);
    }

    private Object handleDel(DelCommand command, Database database) {
        StringRepository repo = new InMemoryStringRepository(database);
        int deleted = 0;
        for (String key : command.getKeys()) {
            if (repo.delete(key)) {
                deleted++;
            }
        }
        return deleted;
    }
}
