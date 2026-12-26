package com.pagtuon.progress.domain;

/** The arithmetic of XP. No database and no Spring, so each rule can be read and tested on its own. */
public final class XpRules {

    private static final int SCENARIO_XP = 100;
    private static final int MINIMUM_SCENARIO_XP = 50;
    private static final int XP_PER_LEVEL = 300;

    private XpRules() {
    }

    /** The cost of the first, second or third hint on a step. */
    public static int hintCost(int hintLevel) {
        return switch (hintLevel) {
            case 1 -> 10;
            case 2 -> 15;
            case 3 -> 25;
            default -> throw new IllegalArgumentException("No hint level " + hintLevel);
        };
    }

    /**
     * The XP for completing a scenario: 100 less the cost of its hints, but never below 50.
     *
     * @param totalHintCost the cost of all hints used in the scenario
     */
    public static int scenarioXp(int totalHintCost) {
        return Math.max(MINIMUM_SCENARIO_XP, SCENARIO_XP - totalHintCost);
    }

    /** Levels start at 1 and go up every 300 XP. */
    public static int level(int totalXp) {
        return 1 + totalXp / XP_PER_LEVEL;
    }
}
