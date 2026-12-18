package com.example.rehearsal.analyzer;

/**
 * text: the statement as it will be executed.
 * normalized: upper case, comments removed, string literals blanked, backticks removed.
 */
public record SqlStatement(String text, String normalized) { }
