package com.sabya.myredis.application.command.command;

import java.util.List;

public class WatchCommand extends Command {

    public WatchCommand(List<String> args) {
        super("WATCH", args);
    }

    public List<String> getKeys() {
        return getArgs();
    }
}
