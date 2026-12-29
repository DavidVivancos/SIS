package sis;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Just enough JSON for one flat object of texts and numbers. */
public final class Json {
    private final String text;
    private int at = 0;

    private Json(String text) {
        this.text = text;
    }

    public static String quote(String text) {
        var out = new StringBuilder("\"");
        for (char c : text.toCharArray())
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c >= 0x20 && c <= 0x7E) out.append(c);
            else out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
        return out.append('"').toString();
    }

    public static Map<String, String> object(String text) {
        var json = new Json(text);
        var out = new LinkedHashMap<String, String>();
        json.expect('{');
        while (json.peek() != '}') {
            if (!out.isEmpty()) json.expect(',');
            String key = json.string();
            json.expect(':');
            out.put(key, json.peek() == '"' ? json.string() : json.plain());
        }
        return out;
    }

    private char take() {
        if (at >= text.length()) throw new IllegalArgumentException("the JSON ends too early");
        return text.charAt(at++);
    }

    private char peek() {
        while (Character.isWhitespace(take())) {}
        return text.charAt(--at);
    }

    private void expect(char c) {
        if (peek() != c) throw new IllegalArgumentException("this is not the JSON we expect");
        at++;
    }

    /** A number, true, false or null. */
    private String plain() {
        int from = at;
        while (at < text.length() && " \t\r\n,}".indexOf(text.charAt(at)) < 0) at++;
        String word = text.substring(from, at);
        if (word.isEmpty() || word.startsWith("[") || word.startsWith("{"))
            throw new IllegalArgumentException("only texts and numbers");
        return word;
    }

    private String string() {
        var out = new StringBuilder();
        expect('"');
        for (char c = take(); c != '"'; c = take()) {
            if (c != '\\') {
                out.append(c);
                continue;
            }
            c = take();
            int known = "bfnrt".indexOf(c);
            if (known >= 0) out.append("\b\f\n\r\t".charAt(known));
            else if (c != 'u') out.append(c);
            else out.append((char) Integer.parseInt("" + take() + take() + take() + take(), 16));
        }
        return out.toString();
    }
}
