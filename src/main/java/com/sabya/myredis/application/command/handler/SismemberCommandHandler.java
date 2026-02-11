package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SismemberCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.set.InMemorySetRepository;
import com.sabya.myredis.domain.set.SetRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class SismemberCommandHandler implements CommandHandler<SismemberCommand> {

    @Override
    public String getCommandName() {
        return "SISMEMBER";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        SismemberCommand cmd = (SismemberCommand) command;
        String key = cmd.getKey();
        String member = cmd.getMember();
        if (key == null || member == null) {
            throw new IllegalArgumentException("SISMEMBER requires key member");
        }
        SetRepository repo = new InMemorySetRepository(database);
        return repo.sismember(key, member) ? 1L : 0L;
    }
}
