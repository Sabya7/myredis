package com.sabya.myredis.application.command.command;

import java.util.List;

public class SaveCommand extends Command {

    public SaveCommand(List<String> args) {
        super("SAVE", args);
    }
}
