package com.sabya.myredis.application.command.command;

import java.util.List;

public class ReplicaofCommand extends Command {

    public ReplicaofCommand(List<String> args) {
        super("REPLICAOF", args);
    }

    public String getHost() {
        return getArgs().size() < 1 ? null : getArgs().get(0);
    }

    public int getPort() {
        return getArgs().size() < 2 ? 0 : Integer.parseInt(getArgs().get(1));
    }
}
