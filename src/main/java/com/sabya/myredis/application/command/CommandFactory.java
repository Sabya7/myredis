package com.sabya.myredis.application.command;

import com.sabya.myredis.application.command.command.*;

import java.util.List;
import java.util.stream.Collectors;

public final class CommandFactory {

    private CommandFactory() {}

    @SuppressWarnings("unchecked")
    public static Command fromParsedArray(List<?> parsed) {
        if (parsed == null || parsed.isEmpty()) {
            throw new IllegalArgumentException("Empty command array");
        }
        List<String> args = parsed.stream()
                .map(o -> o == null ? "" : o.toString())
                .collect(Collectors.toList());
        String name = args.get(0).toUpperCase();
        List<String> cmdArgs = args.size() > 1 ? args.subList(1, args.size()) : List.of();
        return fromNameAndArgs(name, cmdArgs);
    }

    public static Command fromNameAndArgs(String name, List<String> args) {
        return switch (name) {
            case "SET" -> new SetCommand(args);
            case "DEL" -> new DelCommand(args);
            case "INCR" -> new GenericCommand("INCR", args);
            case "LPUSH" -> new LpushCommand(args);
            case "RPUSH" -> new RpushCommand(args);
            case "LPOP" -> new LpopCommand(args);
            case "RPOP" -> new RpopCommand(args);
            case "LRANGE" -> new LrangeCommand(args);
            case "HSET" -> new HsetCommand(args);
            case "HGET" -> new HgetCommand(args);
            case "HGETALL" -> new HgetallCommand(args);
            case "SADD" -> new SaddCommand(args);
            case "SMEMBERS" -> new SmembersCommand(args);
            case "SISMEMBER" -> new SismemberCommand(args);
            case "ZADD" -> new ZaddCommand(args);
            case "ZRANGE" -> new ZrangeCommand(args);
            case "EXPIRE" -> new ExpireCommand(args);
            case "TTL" -> new TtlCommand(args);
            case "MULTI", "EXEC", "DISCARD" -> new GenericCommand(name, args);
            case "WATCH" -> new WatchCommand(args);
            case "SAVE" -> new SaveCommand(args);
            case "BGSAVE" -> new BgsaveCommand(args);
            default -> throw new IllegalArgumentException("Unknown command: " + name);
        };
    }

    private static final java.util.Set<String> WRITE_COMMANDS = java.util.Set.of(
            "SET", "DEL", "INCR", "LPUSH", "RPUSH", "LPOP", "RPOP", "HSET", "SADD", "SREM", "ZADD", "ZREM", "EXPIRE");

    public static boolean isWriteCommand(String name) {
        return WRITE_COMMANDS.contains(name != null ? name.toUpperCase() : "");
    }
}
