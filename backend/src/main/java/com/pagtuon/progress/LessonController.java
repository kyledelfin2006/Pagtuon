package com.pagtuon.progress;

import com.pagtuon.account.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lessons")
class LessonController {

    private final LessonService lessons;

    LessonController(LessonService lessons) {
        this.lessons = lessons;
    }

    @GetMapping
    List<ModuleView> all(@AuthenticationPrincipal CurrentUser user) {
        return lessons.modules(user.id());
    }

    @GetMapping("/{id}")
    LessonView one(@AuthenticationPrincipal CurrentUser user, @PathVariable String id) {
        return lessons.view(user.id(), id);
    }

    @PostMapping("/{id}/quiz")
    QuizResult quiz(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable String id,
            @Valid @RequestBody QuizRequest request) {
        return lessons.submitQuiz(user.id(), id, request.answers());
    }
}
