package com.sabya.myredis.application.command.command;

import lombok.Getter;

import java.util.List;

@Getter
public abstract class Command {

    private final String name;
    private final List<String> args;

    protected Command(String name, List<String> args) {
        this.name = name;
        this.args = args == null ? List.of() : List.copyOf(args);
    }

}
