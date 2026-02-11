package com.sabya.myredis.application.command.command;

import java.util.List;

public class HsetCommand extends Command {

    public HsetCommand(List<String> args) {
        super("HSET", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public String getField() {
        return getArgs().size() < 2 ? null : getArgs().get(1);
    }

    public String getValue() {
        return getArgs().size() < 3 ? null : getArgs().get(2);
    }
}
