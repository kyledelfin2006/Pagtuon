package com.pagtuon.progress.service;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.Lesson;
import com.pagtuon.content.domain.QuizQuestion;
import com.pagtuon.content.service.ContentCatalog;
import com.pagtuon.progress.domain.QuizPass;
import com.pagtuon.progress.dto.LessonView;
import com.pagtuon.progress.dto.ModuleView;
import com.pagtuon.progress.dto.QuizResult;
import com.pagtuon.progress.repository.QuizPassRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reading lessons and passing their quick checks. */
@Service
public class LessonService {

    private final ContentCatalog catalog;
    private final QuizPassRepository quizPasses;

    LessonService(ContentCatalog catalog, QuizPassRepository quizPasses) {
        this.catalog = catalog;
        this.quizPasses = quizPasses;
    }

    @Transactional(readOnly = true)
    public List<ModuleView> modules(long userId) {
        Set<String> passed =
                quizPasses.findByUserId(userId).stream().map(QuizPass::lessonId).collect(Collectors.toSet());
        return catalog.lessons().stream()
                .collect(Collectors.groupingBy(Lesson::module, LinkedHashMap::new, Collectors.mapping(
                        lesson -> new ModuleView.LessonSummary(
                                lesson.id(), lesson.title(), passed.contains(lesson.id())),
                        Collectors.toList())))
                .entrySet().stream()
                .map(module -> new ModuleView(module.getKey(), module.getValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonView view(long userId, String lessonId) {
        Lesson lesson = catalog.lesson(lessonId);
        return new LessonView(
                lesson.id(), lesson.module(), lesson.title(), catalog.markdown(lesson),
                lesson.quickCheck().stream()
                        .map(q -> new LessonView.Question(q.id(), q.question(), q.choices()))
                        .toList(),
                quizPasses.existsByUserIdAndLessonId(userId, lessonId));
    }

    /** Can be repeated without limit. Every question must be answered, and all of them correctly to pass. */
    @Transactional
    public QuizResult submitQuiz(long userId, String lessonId, Map<String, Integer> answers) {
        Lesson lesson = catalog.lesson(lessonId);
        Set<String> questionIds = lesson.quickCheck().stream().map(QuizQuestion::id).collect(Collectors.toSet());
        boolean fits = answers.keySet().equals(questionIds) && lesson.quickCheck().stream().allMatch(question -> {
            Integer answer = answers.get(question.id());
            return answer != null && answer >= 0 && answer < question.choices().size();
        });
        if (!fits) {
            throw ApiException.badRequest("INVALID_ANSWER", "Answer every question with one of its choices.");
        }

        List<String> wrong = lesson.quickCheck().stream()
                .filter(question -> !question.answer().equals(answers.get(question.id())))
                .map(QuizQuestion::id)
                .toList();
        if (!wrong.isEmpty()) {
            return new QuizResult(false, wrong, null);
        }
        quizPasses.insertIfAbsent(userId, lessonId);
        return new QuizResult(true, wrong, lesson.quickCheck().stream()
                .collect(Collectors.toMap(QuizQuestion::id, QuizQuestion::explanation)));
    }
}
