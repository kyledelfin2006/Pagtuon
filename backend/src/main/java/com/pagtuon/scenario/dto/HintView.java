package com.pagtuon.scenario.dto;

/** A hint the user has already asked for, shown as a personal message from {@code from}. */
public record HintView(String stepId, int level, String from, String text, int cost) {
}
