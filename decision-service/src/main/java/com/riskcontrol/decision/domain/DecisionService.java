package com.riskcontrol.decision.domain;

import com.riskcontrol.decision.api.DecisionRequest;
import com.riskcontrol.decision.api.DecisionResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * 决策求值。
 *
 * <p>骨架阶段固定放行，只为把「特征进、处置出」这条链路跑通；
 * 规则求值与名单匹配分别在后续 ticket 替换这里的实现。
 */
@Service
public class DecisionService {

    public DecisionResponse decide(DecisionRequest request) {
        return new DecisionResponse(UUID.randomUUID().toString(), Disposition.PASS, List.of());
    }
}
