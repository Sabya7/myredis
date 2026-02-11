package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.HgetallCommand;
import com.sabya.myredis.domain.hash.HashRepository;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.hash.InMemoryHashRepository;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class HgetallCommandHandler implements CommandHandler<HgetallCommand> {

    @Override
    public String getCommandName() {
        return "HGETALL";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        HgetallCommand cmd = (HgetallCommand) command;
        String key = cmd.getKey();
        if (key == null) {
            throw new IllegalArgumentException("HGETALL requires key");
        }
        HashRepository repo = new InMemoryHashRepository(database);
        Map<String, String> map = repo.hgetall(key);
        List<String> arr = new ArrayList<>();
        map.forEach((f, v) -> {
            arr.add(f);
            arr.add(v);
        });
        return arr;
    }
}
