package com.sabya.myredis.application.command.command;

import java.util.List;

public class RpushCommand extends Command {

    public RpushCommand(List<String> args) {
        super("RPUSH", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }

    public List<String> getElements() {
        return getArgs().size() <= 1 ? List.of() : getArgs().subList(1, getArgs().size());
    }
}
