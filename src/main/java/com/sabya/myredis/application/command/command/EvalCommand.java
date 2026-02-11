package com.sabya.myredis.application.command.command;

import java.util.List;

public class EvalCommand extends Command {

    public EvalCommand(List<String> args) {
        super("EVAL", args);
    }

    public String getScript() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
