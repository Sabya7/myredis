package com.sabya.myredis.application.command.command;

import java.util.List;

public class LrangeCommand extends Command {

    public LrangeCommand(List<String> args) {
        super("LRANGE", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }

    public int getStart() {
        if (getArgs().size() < 2) return 0;
        return Integer.parseInt(getArgs().get(1));
    }

    public int getEnd() {
        if (getArgs().size() < 3) return -1;
        return Integer.parseInt(getArgs().get(2));
    }
}
