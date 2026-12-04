package com.wzj.pythonreview.service;

import com.wzj.pythonreview.entity.RubricItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FunctionalScoreCalculatorTest {

    private final FunctionalScoreCalculator calculator = new FunctionalScoreCalculator();

    @Test
    void keepsPassedScoreWhenBelowFunctionCap() {
        BigDecimal result = calculator.calculate(
                new BigDecimal("45"),
                List.of(rubric("FUNCTION", "60"), rubric("AI", "25"))
        );

        assertThat(result).isEqualByComparingTo("45");
    }

    @Test
    void truncatesPassedScoreAtFunctionCap() {
        BigDecimal result = calculator.calculate(
                new BigDecimal("75"),
                List.of(rubric("FUNCTION", "60"), rubric("MANUAL", "15"))
        );

        assertThat(result).isEqualByComparingTo("60");
    }

    @Test
    void returnsRawScoreWhenNoFunctionRubricExists() {
        BigDecimal result = calculator.calculate(
                new BigDecimal("30"),
                List.of(rubric("AI", "25"), rubric("MANUAL", "15"))
        );

        assertThat(result).isEqualByComparingTo("30");
    }

    @Test
    void treatsNullPassedScoreAsZero() {
        BigDecimal result = calculator.calculate(null, List.of(rubric("FUNCTION", "60")));

        assertThat(result).isEqualByComparingTo("0");
    }

    private RubricItem rubric(String type, String score) {
        RubricItem item = new RubricItem();
        item.setType(type);
        item.setScore(new BigDecimal(score));
        return item;
    }
}
