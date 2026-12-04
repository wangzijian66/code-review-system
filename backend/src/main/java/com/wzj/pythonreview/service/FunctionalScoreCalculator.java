package com.wzj.pythonreview.service;

import com.wzj.pythonreview.entity.RubricItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 功能分计算：测试用例得分求和后，按 FUNCTION 评分点总分封顶。
 */
@Component
public class FunctionalScoreCalculator {

    private static final String FUNCTION = "FUNCTION";

    public BigDecimal calculate(BigDecimal passedScore, List<RubricItem> rubricItems) {
        BigDecimal passed = passedScore == null ? BigDecimal.ZERO : passedScore;
        BigDecimal cap = rubricItems.stream()
                .filter(item -> FUNCTION.equals(item.getType()))
                .map(RubricItem::getScore)
                .map(score -> score == null ? BigDecimal.ZERO : score)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (cap.signum() <= 0) {
            return passed;
        }
        return passed.min(cap);
    }
}
