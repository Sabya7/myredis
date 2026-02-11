package com.sabya.myredis.application.command.command;

import java.util.List;

public class BgrewriteaofCommand extends Command {

    public BgrewriteaofCommand(List<String> args) {
        super("BGREWRITEAOF", args);
    }
}
