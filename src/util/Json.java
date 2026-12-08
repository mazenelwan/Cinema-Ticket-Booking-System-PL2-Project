package util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON writer and parser, so the project needs no external libraries.
 * Objects map to Map, arrays to List, numbers to Long or Double.
 */
public final class Json {
    private final String src;
    private int pos;

    private Json(String src) {
        this.src = src;
    }

    public static String write(Object value) {
        StringBuilder out = new StringBuilder();
        write(value, out, 0);
        return out.toString();
    }

    public static Object parse(String text) {
        Json parser = new Json(text);
        Object value = parser.value();
        parser.skipSpace();
        if (parser.pos != text.length()) {
            throw parser.error("Unexpected trailing content");
        }
        return value;
    }

    private static void write(Object value, StringBuilder out, int depth) {
        if (value == null || value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Map) {
            out.append('{');
            String separator = "";
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                out.append(separator).append('\n').append("  ".repeat(depth + 1));
                quote(entry.getKey().toString(), out);
                out.append(": ");
                write(entry.getValue(), out, depth + 1);
                separator = ",";
            }
            out.append('\n').append("  ".repeat(depth)).append('}');
        } else if (value instanceof List) {
            out.append('[');
            String separator = "";
            for (Object item : (List<?>) value) {
                out.append(separator).append('\n').append("  ".repeat(depth + 1));
                write(item, out, depth + 1);
                separator = ",";
            }
            out.append('\n').append("  ".repeat(depth)).append(']');
        } else {
            quote(value.toString(), out);
        }
    }

    private static void quote(String text, StringBuilder out) {
        out.append('"');
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        out.append('"');
    }

    private Object value() {
        skipSpace();
        char c = peek();
        if (c == '{') {
            pos++;
            Map<String, Object> map = new LinkedHashMap<>();
            while (!consume('}')) {
                skipSpace();
                String key = string();
                expect(':');
                map.put(key, value());
                if (!consume(',')) {
                    expect('}');
                    break;
                }
            }
            return map;
        }
        if (c == '[') {
            pos++;
            List<Object> list = new ArrayList<>();
            while (!consume(']')) {
                list.add(value());
                if (!consume(',')) {
                    expect(']');
                    break;
                }
            }
            return list;
        }
        if (c == '"') {
            return string();
        }
        int start = pos;
        while (pos < src.length() && ",}] \r\n\t".indexOf(src.charAt(pos)) < 0) {
            pos++;
        }
        String token = src.substring(start, pos);
        switch (token) {
            case "true": return Boolean.TRUE;
            case "false": return Boolean.FALSE;
            case "null": return null;
            default:
                try {
                    if (token.matches("-?\\d+")) {
                        return Long.valueOf(token);
                    }
                    return Double.valueOf(token);
                } catch (NumberFormatException e) {
                    throw error("Invalid value '" + token + "'");
                }
        }
    }

    private String string() {
        if (peek() != '"') {
            throw error("Expected a string");
        }
        pos++;
        StringBuilder out = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') {
                return out.toString();
            }
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char escaped = next();
            switch (escaped) {
                case 'n': out.append('\n'); break;
                case 't': out.append('\t'); break;
                case 'r': out.append('\r'); break;
                case 'b': out.append('\b'); break;
                case 'f': out.append('\f'); break;
                case 'u':
                    if (pos + 4 > src.length()) {
                        throw error("Bad unicode escape");
                    }
                    out.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                    pos += 4;
                    break;
                default: out.append(escaped);
            }
        }
    }

    private void skipSpace() {
        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
            pos++;
        }
    }

    private char peek() {
        if (pos >= src.length()) {
            throw error("Unexpected end of file");
        }
        return src.charAt(pos);
    }

    private char next() {
        char c = peek();
        pos++;
        return c;
    }

    private boolean consume(char c) {
        skipSpace();
        if (peek() == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void expect(char c) {
        if (!consume(c)) {
            throw error("Expected '" + c + "'");
        }
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + pos);
    }
}
