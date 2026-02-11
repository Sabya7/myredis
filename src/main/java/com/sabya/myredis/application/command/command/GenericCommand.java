package com.sabya.myredis.application.command.command;

import java.util.List;

/** Generic command for names that don't have a dedicated command class. */
public class GenericCommand extends Command {

    public GenericCommand(String name, List<String> args) {
        super(name, args);
    }
}
