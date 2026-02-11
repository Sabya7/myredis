package com.sabya.myredis.application.command.command;

import java.util.List;

public class HgetCommand extends Command {

    public HgetCommand(List<String> args) {
        super("HGET", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public String getField() {
        return getArgs().size() < 2 ? null : getArgs().get(1);
    }
}
