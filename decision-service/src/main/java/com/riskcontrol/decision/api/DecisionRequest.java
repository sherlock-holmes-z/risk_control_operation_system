package com.riskcontrol.decision.api;

import java.util.Map;

/**
 * 决策请求：业务系统提交的场景与特征。
 *
 * @param scenario 场景（登录 / 转账 / 提现），对应 {@code GLOSSARY.md}「场景」
 * @param features 特征，对应 {@code GLOSSARY.md}「特征」
 */
public record DecisionRequest(String scenario, Map<String, Object> features) {
}
