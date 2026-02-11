package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.ExpireCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class ExpireCommandHandler implements CommandHandler<ExpireCommand> {

    @Override
    public String getCommandName() {
        return "EXPIRE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        ExpireCommand cmd = (ExpireCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("EXPIRE requires key");
        }
        try {
            int seconds = cmd.getSeconds();
            if (!database.exists(key)) {
                return 0L;
            }
            long expireAt = System.currentTimeMillis() + seconds * 1000L;
            database.expire(key, expireAt);
            return 1L;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ERR value is not an integer or out of range");
        }
    }
}
