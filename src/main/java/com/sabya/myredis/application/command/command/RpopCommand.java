package com.sabya.myredis.application.command.command;

import java.util.List;

public class RpopCommand extends Command {

    public RpopCommand(List<String> args) {
        super("RPOP", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
