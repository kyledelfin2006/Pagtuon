package com.pagtuon.scenario.controller;

import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.content.service.ContentCatalog;
import com.pagtuon.progress.service.ProgressService;
import com.pagtuon.scenario.dto.ScenarioSummary;
import com.pagtuon.scenario.dto.TrackView;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The list of scenarios in a track. */
@RestController
class TrackController {

    private final ContentCatalog catalog;
    private final ProgressService progress;

    TrackController(ContentCatalog catalog, ProgressService progress) {
        this.catalog = catalog;
        this.progress = progress;
    }

    /** {@code GET /api/tracks/backend}: every scenario in unlock order, marked locked, open or done. */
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
