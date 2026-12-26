package com.pagtuon.scenario.mapper;

import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.Hint;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.domain.Step;
import com.pagtuon.progress.domain.XpRules;
import com.pagtuon.scenario.domain.HintUsage;
import com.pagtuon.scenario.dto.HintView;
import com.pagtuon.scenario.dto.StepView;
import com.pagtuon.scenario.dto.StepView.NextHint;
import com.pagtuon.scenario.dto.StepView.Option;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** The only place where scenario content is turned into a response, and so the only place it could leak. */
public final class ScenarioViewMapper {

    private ScenarioViewMapper() {
    }

    public static StepView step(
            long userId, Scenario scenario, String stepId, int hintsUsed, boolean replay, boolean suggestHint) {
        Step step = scenario.steps().get(stepId);
        NextHint nextHint = nextHint(step, hintsUsed, replay);
        boolean suggest = suggestHint && nextHint != null;
        return switch (step) {
            case ChoiceStep choice -> new StepView(stepId, "choice", step.question(),
                    choice.choices().stream().map(c -> new Option(c.id(), c.text())).toList(),
                    null, null, nextHint, suggest);
            case SpotBugStep spotBug -> new StepView(stepId, "spot_bug", step.question(),
                    null, spotBug.lines(), null, nextHint, suggest);
            case OrderStepsStep order -> new StepView(stepId, "order_steps", step.question(),
                    null, null, shuffled(order, Objects.hash(userId, scenario.id(), stepId)), nextHint, suggest);
        };
    }

    public static HintView hint(Scenario scenario, HintUsage usage) {
        Hint hint = scenario.steps().get(usage.stepId()).hints().get(usage.hintLevel() - 1);
        return new HintView(usage.stepId(), usage.hintLevel(), hint.from(), hint.text(), usage.cost());
    }

    /** False when the content was edited after the hint was revealed and the hint no longer exists. */
    public static boolean stillExists(Scenario scenario, HintUsage usage) {
        Step step = scenario.steps().get(usage.stepId());
        return step != null && step.hints().size() >= usage.hintLevel();
    }

    private static NextHint nextHint(Step step, int hintsUsed, boolean replay) {
        if (hintsUsed >= step.hints().size()) {
            return null;
        }
        return new NextHint(step.hints().get(hintsUsed).from(), replay ? 0 : XpRules.hintCost(hintsUsed + 1));
    }

    /**
     * The same user always sees the same order, so items do not jump around when the page reloads. Sorting by
     * id first throws away the order in the file: the seed is guessable, and undoing the shuffle must not
     * reveal how the author listed the items.
     */
    private static List<Option> shuffled(OrderStepsStep step, long seed) {
        List<Option> items = new ArrayList<>(step.items().stream()
                .sorted(Comparator.comparing(OrderStepsStep.Item::id))
                .map(item -> new Option(item.id(), item.text()))
                .toList());
        Collections.shuffle(items, new Random(seed));
        return items;
    }
}
