package com.syntaxerror.api.importer;

import java.util.LinkedHashMap;
import java.util.Map;

/** Jekyll 글 맨 위의 머리말(--- ... ---)과 그 아래 본문을 나눠요. */
public record FrontMatter(Map<String, String> values, String body) {

    public static FrontMatter parse(String raw) {
        String text = raw.replace("\r\n", "\n");
        if (!text.startsWith("---\n")) {
            throw new IllegalArgumentException("머리말(---)이 없어요.");
        }
        int end = text.indexOf("\n---", 3);
        if (end < 0) {
            throw new IllegalArgumentException("머리말이 닫히지 않았어요.");
        }
        String header = end > 4 ? text.substring(4, end) : "";
        String rest = text.substring(end + 4);
        int firstNewline = rest.indexOf('\n');
        rest = firstNewline < 0 ? "" : rest.substring(firstNewline + 1);

        Map<String, String> values = new LinkedHashMap<>();
        for (String line : header.split("\n")) {
            int colon = line.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            values.put(line.substring(0, colon).trim(), unquote(line.substring(colon + 1).trim()));
        }
        return new FrontMatter(values, rest.replaceFirst("^\\n+", ""));
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
