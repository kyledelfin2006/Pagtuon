package com.pagtuon.content.exception;

import java.util.List;

/** Stops startup and lists every problem found, so an author can fix them in one pass. */
public class InvalidContentException extends RuntimeException {

    private final List<String> problems;

    public InvalidContentException(List<String> problems) {
        super("Invalid content:\n - " + String.join("\n - ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
