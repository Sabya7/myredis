package com.sabya.myredis.application.command.command;

import java.util.List;

public class ExpireCommand extends Command {

    public ExpireCommand(List<String> args) {
        super("EXPIRE", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public int getSeconds() {
        return getArgs().size() < 2 ? 0 : Integer.parseInt(getArgs().get(1));
    }
}
