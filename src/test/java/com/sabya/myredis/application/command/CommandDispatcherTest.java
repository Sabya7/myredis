package com.sabya.myredis.application.command;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SetCommand;
import com.sabya.myredis.application.command.handler.SetCommandHandler;
import com.sabya.myredis.application.service.WatchService;
import com.sabya.myredis.domain.keyspace.Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandDispatcherTest {

    private CommandDispatcher dispatcher;
    private Database database;

    @BeforeEach
    void setUp() {
        dispatcher = new CommandDispatcher(List.of(new SetCommandHandler()), new WatchService());
        database = new Database();
    }

    @Test
    void dispatch_setCommand_returnsOk() {
        SetCommand command = new SetCommand("key", "value");
        Object result = dispatcher.dispatch(command, database);
        assertEquals("OK", result);
    }

    @Test
    void dispatch_setCommand_withArgsList_routesToSetHandler() {
        SetCommand command = new SetCommand(List.of("foo", "bar"));
        Object result = dispatcher.dispatch(command, database);
        assertEquals("OK", result);
    }

    @Test
    void dispatch_unknownCommand_throws() {
        // Use a concrete but unregistered command type (same package, so we can instantiate)
        UnknownTestCommand command = new UnknownTestCommand();
        assertThrows(IllegalArgumentException.class, () -> dispatcher.dispatch(command, database));
    }

    /** Minimal command implementation for testing unknown-command behaviour. */
    private static class UnknownTestCommand extends Command {
        UnknownTestCommand() {
            super("UNKNOWN_CMD", List.of());
        }
    }
}
