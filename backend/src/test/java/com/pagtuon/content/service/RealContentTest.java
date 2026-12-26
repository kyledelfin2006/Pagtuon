package com.pagtuon.content.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.content.domain.Channel;
import com.pagtuon.content.domain.Lesson;
import com.pagtuon.content.domain.Message;
import com.pagtuon.content.domain.Scenario;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Loads the real content folder, so CI fails when a published file is broken. */
class RealContentTest {

    @Test
    void theRealContentIsValid() {
        ContentCatalog catalog = new ContentLoader().load(Path.of("..", "content"));

        Scenario first = catalog.scenarios().getFirst();
        assertThat(first.id()).isEqualTo("backend-001");
        assertThat(first.firstStepAfterLesson()).isEqualTo("spot");
        assertThat(first.messages()).extracting(Message::channel).containsOnly(Channel.GROUP);
        assertThat(catalog.markdown(catalog.lesson("http-status-codes"))).startsWith("# HTTP status codes");
        assertThat(catalog.scenarios()).extracting(Scenario::difficulty).as("easy scenarios come first").isSorted();
    }

    @Test
    void theRestApiLessonsAreInTeachingOrder() {
        ContentCatalog catalog = new ContentLoader().load(Path.of("..", "content"));

        assertThat(catalog.lessons()).filteredOn(lesson -> lesson.module().equals("rest-apis"))
                .extracting(Lesson::id)
                .containsExactly("resource-oriented-design", "http-status-codes", "statelessness", "idempotency");
        assertThat(catalog.lessons()).extracting(catalog::markdown)
                .allSatisfy(text -> assertThat(text).contains("## The essentials", "## References"));
    }
}
