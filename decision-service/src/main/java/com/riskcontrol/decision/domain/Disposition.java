package com.riskcontrol.decision.domain;

/**
 * 处置：决策结果里「这请求该怎么处理」（{@code GLOSSARY.md}「处置」）。
 *
 * <p>本枚举即对外契约里的取值集合，随决策响应一同序列化。
 */
public enum Disposition {

    /** 放行。 */
    PASS,

    /** 拦截。 */
    BLOCK,

    /** 转人工：命中高危，运营侧据此生成工单。 */
    MANUAL_REVIEW,

    /** 降额。 */
    REDUCE_AMOUNT,

    /** 验证码。 */
    CAPTCHA
}
