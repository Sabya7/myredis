package com.sabya.myredis.application.command.command;

import java.util.List;

public class HgetallCommand extends Command {

    public HgetallCommand(List<String> args) {
        super("HGETALL", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
