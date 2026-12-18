package com.example.rehearsal.analyzer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Splits a script on ';' while respecting quotes, backticks and comments. */
public final class SqlSplitter {

    private SqlSplitter() { }

    public static List<SqlStatement> split(String script) {
        List<SqlStatement> result = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        StringBuilder norm = new StringBuilder();
        boolean executableComment = false;
        int n = script.length();
        int i = 0;
        if (n > 0 && script.charAt(0) == '\uFEFF') {
            i = 1; // byte order mark added by some Windows editors
        }
        while (i < n) {
            char c = script.charAt(i);
            char next = i + 1 < n ? script.charAt(i + 1) : '\0';
            if (c == '\'' || c == '"' || c == '`') {
                int end = closingQuote(script, i);
                String token = script.substring(i, end + 1);
                text.append(token);
                if (c == '`') {
                    norm.append(token, 1, token.length() - 1);
                } else {
                    norm.append("''");
                }
                i = end + 1;
            } else if (c == '#' || (c == '-' && next == '-'
                    && (i + 2 >= n || Character.isWhitespace(script.charAt(i + 2))))) {
                while (i < n && script.charAt(i) != '\n') {
                    i++;
                }
                text.append(' ');
                norm.append(' ');
            } else if (c == '/' && next == '*') {
                if (i + 2 < n && script.charAt(i + 2) == '!') {
                    // MySQL EXECUTES the content of /*! ... */, so it must be analyzed
                    executableComment = true;
                    int j = i + 3;
                    while (j < n && Character.isDigit(script.charAt(j))) {
                        j++;
                    }
                    text.append(script, i, j);
                    norm.append(' ');
                    i = j;
                } else {
                    int end = script.indexOf("*/", i + 2);
                    if (end < 0) {
                        throw new IllegalArgumentException("Unclosed /* comment");
                    }
                    text.append(' ');
                    norm.append(' ');
                    i = end + 2;
                }
            } else if (executableComment && c == '*' && next == '/') {
                executableComment = false;
                text.append("*/");
                norm.append(' ');
                i += 2;
            } else if (c == ';') {
                add(result, text, norm);
                i++;
            } else {
                text.append(c);
                norm.append(c);
                i++;
            }
        }
        add(result, text, norm);
        return result;
    }

    private static int closingQuote(String s, int start) {
        char quote = s.charAt(start);
        for (int i = start + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && quote != '`') {
                i++;
            } else if (c == quote) {
                if (i + 1 < s.length() && s.charAt(i + 1) == quote) {
                    i++; // doubled quote is an escaped quote
                } else {
                    return i;
                }
            }
        }
        throw new IllegalArgumentException("Unclosed quote in SQL script");
    }

    private static void add(List<SqlStatement> out, StringBuilder text, StringBuilder norm) {
        String normalized = norm.toString().replaceAll("\\s+", " ").trim().toUpperCase(Locale.ROOT);
        if (!normalized.isEmpty()) {
            if (normalized.startsWith("DELIMITER ")
                    || normalized.matches("CREATE .*\\b(PROCEDURE|FUNCTION|TRIGGER|EVENT)\\b.*")) {
                throw new IllegalArgumentException(
                        "Stored procedures, functions, triggers, events and DELIMITER are not supported");
            }
            out.add(new SqlStatement(text.toString().trim(), normalized));
        }
        text.setLength(0);
        norm.setLength(0);
    }
}
