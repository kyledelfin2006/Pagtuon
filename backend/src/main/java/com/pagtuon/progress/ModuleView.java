package com.pagtuon.progress;

import java.util.List;

public record ModuleView(String module, List<LessonSummary> lessons) {

    public record LessonSummary(String id, String title, boolean passed) {
    }
}
