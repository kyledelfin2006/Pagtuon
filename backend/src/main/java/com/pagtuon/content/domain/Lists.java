package com.pagtuon.content.domain;

import java.util.List;

final class Lists {

    private Lists() {
    }

    /** An immutable copy, or an empty list when the field is missing from the file. */
    static <T> List<T> copy(List<T> list) {
        return list == null ? List.of() : List.copyOf(list);
    }
}
