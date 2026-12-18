package com.example.rehearsal.api;

import com.example.rehearsal.model.Severity;

public record FindingView(String ruleName, Severity severity, String message, String suggestion) { }
