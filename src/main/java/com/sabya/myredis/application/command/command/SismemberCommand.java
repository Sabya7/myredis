package com.sabya.myredis.application.command.command;

import java.util.List;

public class SismemberCommand extends Command {

    public SismemberCommand(List<String> args) {
        super("SISMEMBER", args);
    }

    public String getKey() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public String getMember() {
        return getArgs().size() < 2 ? null : getArgs().get(1);
    }
}
