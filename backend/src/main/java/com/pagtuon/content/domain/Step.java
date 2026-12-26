package com.pagtuon.content.domain;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;

/**
 * One question in a scenario. The interface is sealed, so a {@code switch} over a step must cover every type
 * and stops compiling when a new type is added.
 *
 * <p>Steps contain answers and feedback. Controllers return views, never steps.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ChoiceStep.class, name = "choice"),
        @JsonSubTypes.Type(value = SpotBugStep.class, name = "spot_bug"),
        @JsonSubTypes.Type(value = OrderStepsStep.class, name = "order_steps")
})
public sealed interface Step permits ChoiceStep, SpotBugStep, OrderStepsStep {

    /** What the user is asked. */
    String question();

    /** Revealed one at a time, in this order. */
    List<Hint> hints();

    /** The id of the next step, or null when this is the last one. */
    String next();
}
