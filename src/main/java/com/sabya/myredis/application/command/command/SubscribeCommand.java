package com.sabya.myredis.application.command.command;

import java.util.List;

public class SubscribeCommand extends Command {

    public SubscribeCommand(List<String> args) {
        super("SUBSCRIBE", args);
    }

    public List<String> getChannels() {
        return getArgs();
    }
}
