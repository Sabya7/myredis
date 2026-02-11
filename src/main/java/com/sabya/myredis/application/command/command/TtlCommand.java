package com.sabya.myredis.application.command.command;

import java.util.List;

public class TtlCommand extends Command {

    public TtlCommand(List<String> args) {
        super("TTL", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
