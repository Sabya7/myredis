package com.sabya.myredis.application.command.command;

import java.util.List;

public class SmembersCommand extends Command {

    public SmembersCommand(List<String> args) {
        super("SMEMBERS", args);
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
