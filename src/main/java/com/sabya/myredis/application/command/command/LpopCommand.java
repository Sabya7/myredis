package com.sabya.myredis.application.command.command;

import java.util.List;

public class LpopCommand extends Command {

    public LpopCommand(List<String> args) {
        super("LPOP", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
