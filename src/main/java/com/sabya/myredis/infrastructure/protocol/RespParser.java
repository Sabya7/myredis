package com.sabya.myredis.infrastructure.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
public class RespParser {

    private static final String CRLF = "\r\n";

    
    public Object parse(String respMessage) {
        if (respMessage == null || respMessage.isEmpty()) {
            throw new RespParseException("Empty RESP message");
        }

        ParseResult result = parseFrom(respMessage, 0);
        if (result.consumed < 0) {
            throw new RespParseException("Incomplete RESP message");
        }
        if (result.consumed != respMessage.length()) {
            throw new RespParseException("Extra data after RESP message");
        }
        return result.value;
    }

    
    public Optional<Object> tryParse(String respMessage) {
        return tryParseWithConsumed(respMessage).map(r -> r.value);
    }

    
    public Optional<RespParseResult> tryParseWithConsumed(String respMessage) {
        if (respMessage == null || respMessage.isEmpty()) {
            return Optional.empty();
        }
        try {
            ParseResult result = parseFrom(respMessage, 0);
            if (result.consumed < 0) {
                return Optional.empty();
            }
            return Optional.of(new RespParseResult(result.value, result.consumed));
        } catch (RespParseException e) {
            if (e.getMessage() != null && e.getMessage().contains("incomplete")) {
                return Optional.empty();
            }
            throw e;
        }
    }

    
    public record RespParseResult(Object value, int consumed) {}

    
    private ParseResult parseFrom(String input, int start) {
        if (start >= input.length()) {
            return new ParseResult(null, -1);
        }

        char firstChar = input.charAt(start);
        RespType type = getRespType(firstChar);

        return switch (type) {
            case SIMPLE_STRING -> parseSimpleStringFrom(input, start);
            case ERROR -> parseErrorFrom(input, start);
            case INTEGER -> parseIntegerFrom(input, start);
            case BULK_STRING -> parseBulkStringFrom(input, start);
            case ARRAY -> parseArrayFrom(input, start);
            case NULL -> throw new RespParseException("Unexpected NULL type");
        };
    }

    private ParseResult parseSimpleStringFrom(String input, int start) {
        int crlf = input.indexOf(CRLF, start);
        if (crlf < 0) {
            return new ParseResult(null, -1);
        }
        String value = input.substring(start + 1, crlf);
        return new ParseResult(value, crlf + CRLF.length() - start);
    }

    private ParseResult parseErrorFrom(String input, int start) {
        int crlf = input.indexOf(CRLF, start);
        if (crlf < 0) {
            return new ParseResult(null, -1);
        }
        String message = input.substring(start + 1, crlf);
        return new ParseResult(RespError.of(message), crlf + CRLF.length() - start);
    }

    private ParseResult parseIntegerFrom(String input, int start) {
        int crlf = input.indexOf(CRLF, start);
        if (crlf < 0) {
            return new ParseResult(null, -1);
        }
        String numberStr = input.substring(start + 1, crlf);
        try {
            int value = Integer.parseInt(numberStr);
            return new ParseResult(value, crlf + CRLF.length() - start);
        } catch (NumberFormatException e) {
            throw new RespParseException("Invalid integer format: " + numberStr, e);
        }
    }

    private ParseResult parseBulkStringFrom(String input, int start) {
        int firstCrlf = input.indexOf(CRLF, start);
        if (firstCrlf < 0) {
            return new ParseResult(null, -1);
        }
        String lengthStr = input.substring(start + 1, firstCrlf);
        int length;
        try {
            length = Integer.parseInt(lengthStr);
        } catch (NumberFormatException e) {
            throw new RespParseException("Invalid bulk string length: " + lengthStr, e);
        }


        if (length < 0) {
            if (length != -1) {
                throw new RespParseException("Invalid bulk string length: " + length);
            }
            return new ParseResult(null, firstCrlf + CRLF.length() - start);
        }


        int dataStart = firstCrlf + CRLF.length();
        int dataEnd = dataStart + length;
        if (input.length() < dataEnd + CRLF.length()) {
            return new ParseResult(null, -1);
        }
        if (!input.startsWith(CRLF, dataEnd)) {
            throw new RespParseException("Bulk string not terminated with CRLF");
        }
        String data = input.substring(dataStart, dataEnd);
        return new ParseResult(data, dataEnd + CRLF.length() - start);
    }

    private ParseResult parseArrayFrom(String input, int start) {
        int firstCrlf = input.indexOf(CRLF, start);
        if (firstCrlf < 0) {
            return new ParseResult(null, -1);
        }
        String countStr = input.substring(start + 1, firstCrlf);
        int count;
        try {
            count = Integer.parseInt(countStr);
        } catch (NumberFormatException e) {
            throw new RespParseException("Invalid array length: " + countStr, e);
        }


        if (count < 0) {
            if (count != -1) {
                throw new RespParseException("Invalid array length: " + count);
            }
            return new ParseResult(null, firstCrlf + CRLF.length() - start);
        }

        List<Object> elements = new ArrayList<>();
        int pos = firstCrlf + CRLF.length();

        for (int i = 0; i < count; i++) {
            if (pos >= input.length()) {
                return new ParseResult(null, -1);
            }
            ParseResult elementResult = parseFrom(input, pos);
            if (elementResult.consumed < 0) {
                return new ParseResult(null, -1);
            }
            elements.add(elementResult.value);
            pos += elementResult.consumed;
        }

        return new ParseResult(elements, pos - start);
    }

    private record ParseResult(Object value, int consumed) {}

    public String parseSimpleString(String respMessage) {
        if (!respMessage.startsWith("+")) {
            throw new RespParseException("Not a simple string: " + respMessage);
        }
        if (!respMessage.endsWith(CRLF)) {
            throw new RespParseException("Simple string must end with \\r\\n");
        }

        return respMessage.substring(1, respMessage.length() - CRLF.length());
    }

    
    public RespError parseError(String respMessage) {
        if (!respMessage.startsWith("-")) {
            throw new RespParseException("Not an error: " + respMessage);
        }
        if (!respMessage.endsWith(CRLF)) {
            throw new RespParseException("Error must end with \\r\\n");
        }

        String message = respMessage.substring(1, respMessage.length() - CRLF.length());
        return RespError.of(message);
    }

    
    public Integer parseInteger(String respMessage) {
        if (!respMessage.startsWith(":")) {
            throw new RespParseException("Not an integer: " + respMessage);
        }
        if (!respMessage.endsWith(CRLF)) {
            throw new RespParseException("Integer must end with \\r\\n");
        }

        String numberStr = respMessage.substring(1, respMessage.length() - CRLF.length());
        try {
            return Integer.parseInt(numberStr);
        } catch (NumberFormatException e) {
            throw new RespParseException("Invalid integer format: " + numberStr, e);
        }
    }

    
    public Object parseNull() {
        return null;
    }

    
    private RespType getRespType(char firstChar) {
        return switch (firstChar) {
            case '+' -> RespType.SIMPLE_STRING;
            case '-' -> RespType.ERROR;
            case ':' -> RespType.INTEGER;
            case '$' -> RespType.BULK_STRING;
            case '*' -> RespType.ARRAY;
            default -> throw new RespParseException("Unknown RESP type prefix: " + firstChar);
        };
    }
}
