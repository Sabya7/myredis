package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.ZaddCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.sortedset.InMemorySortedSetRepository;
import com.sabya.myredis.domain.sortedset.SortedSetRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class ZaddCommandHandler implements CommandHandler<ZaddCommand> {

    @Override
    public String getCommandName() {
        return "ZADD";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        ZaddCommand cmd = (ZaddCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("ZADD requires key");
        }
        try {
            double score = cmd.getScore();
            String member = cmd.getMember();
            if (member == null) {
                throw new IllegalArgumentException("ZADD requires score member");
            }
            SortedSetRepository repo = new InMemorySortedSetRepository(database);
            return repo.zadd(key, score, member);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ERR value is not a valid float");
        }
    }
}
