package com.sabya.myredis.application.command.command;

import java.util.List;

public class SetCommand extends Command {

    public SetCommand(List<String> args) {
        super("SET", args);
    }

    public SetCommand(String key, String value) {
        super("SET", List.of(key, value));
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }

    public String getValue() {
        return getArgs().size() < 2 ? null : getArgs().get(1);
    }
}
