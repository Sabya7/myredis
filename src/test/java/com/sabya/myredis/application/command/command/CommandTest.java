package com.sabya.myredis.application.command.command;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandTest {

    @Test
    void setCommand_withKeyValue() {
        SetCommand cmd = new SetCommand("mykey", "myvalue");
        assertEquals("SET", cmd.getName());
        assertEquals(List.of("mykey", "myvalue"), cmd.getArgs());
        assertEquals("mykey", cmd.getKey());
        assertEquals("myvalue", cmd.getValue());
    }

    @Test
    void setCommand_withArgsList() {
        SetCommand cmd = new SetCommand(List.of("key", "value"));
        assertEquals("SET", cmd.getName());
        assertEquals("key", cmd.getKey());
        assertEquals("value", cmd.getValue());
    }

    @Test
    void setCommand_argsAreImmutable() {
        List<String> args = new java.util.ArrayList<>(List.of("a", "b"));
        SetCommand cmd = new SetCommand(args);
        args.add("c");
        assertEquals(2, cmd.getArgs().size());
        assertEquals(List.of("a", "b"), cmd.getArgs());
    }

    @Test
    void delCommand_withKeys() {
        DelCommand cmd = new DelCommand("k1", "k2", "k3");
        assertEquals("DEL", cmd.getName());
        assertEquals(List.of("k1", "k2", "k3"), cmd.getKeys());
    }

    @Test
    void delCommand_withArgsList() {
        DelCommand cmd = new DelCommand(List.of("key1", "key2"));
        assertEquals("DEL", cmd.getName());
        assertEquals(2, cmd.getKeys().size());
    }

    @Test
    void command_argsCopyIsImmutable() {
        DelCommand cmd = new DelCommand(List.of("x"));
        assertThrows(UnsupportedOperationException.class, () -> cmd.getArgs().add("y"));
    }
}
