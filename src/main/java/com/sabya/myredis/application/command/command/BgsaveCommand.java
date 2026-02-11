package com.sabya.myredis.application.command.command;

import java.util.List;

public class BgsaveCommand extends Command {

    public BgsaveCommand(List<String> args) {
        super("BGSAVE", args);
    }
}
