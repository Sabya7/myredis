package com.sabya.myredis.application.command.command;

import java.util.List;

public class ZrangeCommand extends Command {

    public ZrangeCommand(List<String> args) {
        super("ZRANGE", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public int getStart() {
        return getArgs().size() < 2 ? 0 : Integer.parseInt(getArgs().get(1));
    }

    public int getEnd() {
        return getArgs().size() < 3 ? -1 : Integer.parseInt(getArgs().get(2));
    }
}
