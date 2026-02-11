package com.sabya.myredis.application.command.command;

import java.util.List;

public class DelCommand extends Command {

    public DelCommand(List<String> args) {
        super("DEL", args);
    }

    public DelCommand(String... keys) {
        super("DEL", List.of(keys));
    }

    public List<String> getKeys() {
        return getArgs();
    }
}
