package com.sabya.myredis.infrastructure.protocol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RespParserTest {

    private RespParser parser;

    @BeforeEach
    void setUp() {
        parser = new RespParser();
    }

    @Test
    void parseSimpleString_ok() {
        Object result = parser.parse("+OK\r\n");
        assertEquals("OK", result);
        assertInstanceOf(String.class, result);
    }

    @Test
    void parseSimpleString_pong() {
        Object result = parser.parse("+PONG\r\n");
        assertEquals("PONG", result);
    }

    @Test
    void parseSimpleString_empty() {
        Object result = parser.parse("+\r\n");
        assertEquals("", result);
    }

    @Test
    void parseSimpleString_withSpaces() {
        Object result = parser.parse("+Hello World\r\n");
        assertEquals("Hello World", result);
    }

    @Test
    void parseSimpleString_missingCrlf() {
        assertThrows(RespParseException.class, () -> parser.parse("+OK"));
    }

    @Test
    void parseSimpleString_wrongPrefix() {
        assertThrows(RespParseException.class, () -> parser.parseSimpleString("-OK\r\n"));
    }

    @Test
    void parseInteger_positive() {
        Object result = parser.parse(":100\r\n");
        assertEquals(100, result);
        assertInstanceOf(Integer.class, result);
    }

    @Test
    void parseInteger_zero() {
        Object result = parser.parse(":0\r\n");
        assertEquals(0, result);
    }

    @Test
    void parseInteger_negative() {
        Object result = parser.parse(":-1\r\n");
        assertEquals(-1, result);
    }

    @Test
    void parseInteger_large() {
        Object result = parser.parse(":123456789\r\n");
        assertEquals(123456789, result);
    }

    @Test
    void parseInteger_missingCrlf() {
        assertThrows(RespParseException.class, () -> parser.parse(":100"));
    }

    @Test
    void parseInteger_invalidFormat() {
        assertThrows(RespParseException.class, () -> parser.parse(":abc\r\n"));
    }

    @Test
    void parseInteger_wrongPrefix() {
        assertThrows(RespParseException.class, () -> parser.parseInteger("+100\r\n"));
    }

    @Test
    void parseNull() {
        Object result = parser.parse("$-1\r\n");
        assertNull(result);
    }

    @Test
    void parseNull_missingCrlf() {
        assertThrows(RespParseException.class, () -> parser.parse("$-1"));
    }

    @Test
    void parseError_generic() {
        Object result = parser.parse("-ERR unknown command\r\n");
        assertInstanceOf(RespError.class, result);
        RespError error = (RespError) result;
        assertEquals("ERR unknown command", error.message());
    }

    @Test
    void parseError_wrongType() {
        Object result = parser.parse("-WRONGTYPE Operation against a key holding the wrong kind of value\r\n");
        assertInstanceOf(RespError.class, result);
        RespError error = (RespError) result;
        assertEquals("WRONGTYPE Operation against a key holding the wrong kind of value", error.message());
    }

    @Test
    void parseError_empty() {
        Object result = parser.parse("-\r\n");
        assertInstanceOf(RespError.class, result);
        RespError error = (RespError) result;
        assertEquals("", error.message());
    }

    @Test
    void parseError_missingCrlf() {
        assertThrows(RespParseException.class, () -> parser.parse("-ERR message"));
    }

    @Test
    void parseError_wrongPrefix() {
        assertThrows(RespParseException.class, () -> parser.parseError("+ERR message\r\n"));
    }

    @Test
    void parse_emptyString() {
        assertThrows(RespParseException.class, () -> parser.parse(""));
    }

    @Test
    void parse_nullString() {
        assertThrows(RespParseException.class, () -> parser.parse(null));
    }

    @Test
    void parse_unknownType() {
        assertThrows(RespParseException.class, () -> parser.parse("@unknown\r\n"));
    }

    @Test
    void parseSimpleString_directMethod() {
        String result = parser.parseSimpleString("+OK\r\n");
        assertEquals("OK", result);
    }

    @Test
    void parseInteger_directMethod() {
        Integer result = parser.parseInteger(":42\r\n");
        assertEquals(42, result);
    }

    @Test
    void parseError_directMethod() {
        RespError result = parser.parseError("-ERR test\r\n");
        assertEquals("ERR test", result.message());
    }
}
