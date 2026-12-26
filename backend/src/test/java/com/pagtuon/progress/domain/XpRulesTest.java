package com.pagtuon.progress.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class XpRulesTest {

    @ParameterizedTest
    @CsvSource({"1, 10", "2, 15", "3, 25"})
    void hintsCostMoreEachTime(int level, int cost) {
        assertThat(XpRules.hintCost(level)).isEqualTo(cost);
    }

    @Test
    void thereIsNoFourthHint() {
        assertThatIllegalArgumentException().isThrownBy(() -> XpRules.hintCost(4));
    }

    @ParameterizedTest
    @CsvSource({"0, 100", "10, 90", "50, 50", "51, 50", "500, 50"})
    void hintsReduceXpButNeverBelowFifty(int hintCost, int xp) {
        assertThat(XpRules.scenarioXp(hintCost)).isEqualTo(xp);
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "299, 1", "300, 2", "599, 2", "600, 3"})
    void aLevelTakesThreeHundredXp(int totalXp, int level) {
        assertThat(XpRules.level(totalXp)).isEqualTo(level);
    }
}
