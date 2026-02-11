package com.sabya.myredis.application.command;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.service.WatchService;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CommandDispatcher {

    private static final Set<String> TRANSACTION_CMDS = Set.of("MULTI", "EXEC", "DISCARD", "WATCH");
    private static final Set<String> WRITE_CMDS = Set.of(
            "SET", "DEL", "INCR", "LPUSH", "RPUSH", "LPOP", "RPOP", "HSET", "HDEL", "SADD", "SREM", "ZADD", "ZREM", "EXPIRE");

    private final Map<String, CommandHandler<?>> handlers;
    private final WatchService watchService;

    public CommandDispatcher(List<CommandHandler<?>> handlerList, WatchService watchService) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toUnmodifiableMap(CommandHandler::getCommandName, h -> h));
        this.watchService = watchService;
    }

    public Object dispatch(Command command, Database database) {
        return dispatch(command, database, null);
    }

    public Object dispatch(Command command, Database database, ClientConnection client) {
        if (client != null && client.isTransactionMode() && !TRANSACTION_CMDS.contains(command.getName())) {
            client.getQueuedCommands().add(command);
            return "QUEUED";
        }
        CommandHandler<?> handler = handlers.get(command.getName());
        if (handler == null) {
            throw new IllegalArgumentException("Unknown command: " + command.getName());
        }
        Object result = handler.handle(command, database, client);
        if (WRITE_CMDS.contains(command.getName())) {
            for (String key : getModifiedKeys(command)) {
                watchService.notifyKeyModified(key);
            }
        }
        return result;
    }

    private static List<String> getModifiedKeys(Command command) {
        List<String> args = command.getArgs();
        if (args == null || args.isEmpty()) return Collections.emptyList();
        String name = command.getName();
        if ("SET".equals(name) || "INCR".equals(name) || "LPUSH".equals(name) || "RPUSH".equals(name)
                || "LPOP".equals(name) || "RPOP".equals(name) || "HSET".equals(name) || "HDEL".equals(name)
                || "SADD".equals(name) || "ZADD".equals(name) || "EXPIRE".equals(name)) {
            return List.of(args.get(0));
        }
        if ("DEL".equals(name) || "ZREM".equals(name) || "SREM".equals(name)) {
            return args;
        }
        return Collections.emptyList();
    }
}
