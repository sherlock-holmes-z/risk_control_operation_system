package com.riskcontrol.decision.api;

/**
 * 命中明细的一项：某个规则或某份名单被这请求命中。
 *
 * @param kind 命中对象类型：{@code RULE} 或 {@code LIST}
 * @param id   对象标识（规则 ID 或名单项）
 */
public record Hit(String kind, String id) {
}
