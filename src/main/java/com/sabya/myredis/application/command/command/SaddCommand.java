package com.sabya.myredis.application.command.command;

import java.util.List;

public class SaddCommand extends Command {

    public SaddCommand(List<String> args) {
        super("SADD", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }

    public List<String> getMembers() {
        return getArgs().size() <= 1 ? List.of() : getArgs().subList(1, getArgs().size());
    }
}
