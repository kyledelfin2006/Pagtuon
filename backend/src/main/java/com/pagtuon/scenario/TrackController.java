package com.pagtuon.scenario;

import com.pagtuon.account.CurrentUser;
import com.pagtuon.content.ContentCatalog;
import com.pagtuon.content.Difficulty;
import com.pagtuon.content.Message;
import com.pagtuon.progress.ProgressService;
import com.pagtuon.progress.ScenarioStatus;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TrackController {

    record TrackView(List<ScenarioSummary> scenarios) {
    }

    /** {@code opening} is the first message of the scenario, which shows what it is about. */
    record ScenarioSummary(
            String id, String title, String skill, Difficulty difficulty, int xp, ScenarioStatus status,
            Message opening) {
    }

    private final ContentCatalog catalog;
    private final ProgressService progress;

    TrackController(ContentCatalog catalog, ProgressService progress) {
        this.catalog = catalog;
        this.progress = progress;
    }

    @GetMapping("/api/tracks/backend")
    TrackView backend(@AuthenticationPrincipal CurrentUser user) {
        Set<String> completed = progress.completedScenarioIds(user.id());
        return new TrackView(catalog.scenarios().stream()
                .map(scenario -> new ScenarioSummary(scenario.id(), scenario.title(), scenario.skill(),
                        scenario.difficulty(), scenario.xp(), progress.status(scenario, completed),
                        scenario.messages().getFirst()))
                .toList());
    }
}
