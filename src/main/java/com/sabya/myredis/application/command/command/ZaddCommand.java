package com.sabya.myredis.application.command.command;

import java.util.List;

public class ZaddCommand extends Command {

    public ZaddCommand(List<String> args) {
        super("ZADD", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public double getScore() {
        return getArgs().size() < 2 ? 0 : Double.parseDouble(getArgs().get(1));
    }

    public String getMember() {
        return getArgs().size() < 3 ? null : getArgs().get(2);
    }
}
