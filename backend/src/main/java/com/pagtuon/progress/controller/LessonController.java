package com.pagtuon.progress.controller;

import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.progress.dto.LessonView;
import com.pagtuon.progress.dto.ModuleView;
import com.pagtuon.progress.dto.QuizRequest;
import com.pagtuon.progress.dto.QuizResult;
import com.pagtuon.progress.service.LessonService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lessons and their quick checks. */
@RestController
@RequestMapping("/api/lessons")
class LessonController {

    private final LessonService lessons;

    LessonController(LessonService lessons) {
        this.lessons = lessons;
    }

    /** {@code GET /api/lessons}: all lessons by module. */
    @GetMapping
    List<ModuleView> all(@AuthenticationPrincipal CurrentUser user) {
        return lessons.modules(user.id());
    }

    /** {@code GET /api/lessons/{id}}: one lesson and its quick check. */
    @GetMapping("/{id}")
    LessonView one(@AuthenticationPrincipal CurrentUser user, @PathVariable String id) {
        return lessons.view(user.id(), id);
    }

    /** {@code POST /api/lessons/{id}/quiz}: grades the quick check. */
    @PostMapping("/{id}/quiz")
    QuizResult quiz(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable String id,
            @Valid @RequestBody QuizRequest request) {
        return lessons.submitQuiz(user.id(), id, request.answers());
    }
}
