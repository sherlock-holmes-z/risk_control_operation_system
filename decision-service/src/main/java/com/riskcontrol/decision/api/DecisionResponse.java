package com.riskcontrol.decision.api;

import com.riskcontrol.decision.domain.Disposition;

import java.util.List;

/**
 * 决策结果：一次求值的最终产物（{@code GLOSSARY.md}「决策」）。
 *
 * @param decisionId  决策流水号，审计回溯用
 * @param disposition 处置
 * @param hits        命中明细，未命中也返回空数组而非 null
 */
public record DecisionResponse(String decisionId, Disposition disposition, List<Hit> hits) {
}
