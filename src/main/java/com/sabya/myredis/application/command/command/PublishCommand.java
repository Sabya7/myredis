package com.sabya.myredis.application.command.command;

import java.util.List;

public class PublishCommand extends Command {

    public PublishCommand(List<String> args) {
        super("PUBLISH", args);
    }

    public String getChannel() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }

    public String getMessage() {
        return getArgs().size() < 2 ? null : getArgs().get(1);
    }
}
