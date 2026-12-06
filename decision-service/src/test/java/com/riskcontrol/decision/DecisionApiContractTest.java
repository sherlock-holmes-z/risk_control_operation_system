package com.riskcontrol.decision;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 缝 1：决策服务对外 HTTP 契约。
 *
 * <p>断言的是业务系统看到的东西——提交特征，拿到处置、命中明细与流水号——
 * 不关心内部是固定处置还是规则求值。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DecisionApiContractTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort
    private int port;

    @Test
    void decisionReturnsFixedDisposition() throws Exception {
        JsonNode decision = decide();

        assertThat(decision.get("disposition").asText()).isEqualTo("PASS");
        assertThat(decision.get("decisionId").asText()).isNotBlank();
        assertThat(decision.get("hits").isArray()).isTrue();
        assertThat(decision.get("hits")).isEmpty();
    }

    @Test
    void decisionIdIsUniquePerDecision() throws Exception {
        String first = decide().get("decisionId").asText();
        String second = decide().get("decisionId").asText();

        assertThat(first).isNotBlank();
        assertThat(second).isNotEqualTo(first);
    }

    private JsonNode decide() throws Exception {
        var body = Map.of(
                "scenario", "TRANSFER",
                "features", Map.of("accountId", "A-1001", "amount", 120_000, "ip", "10.0.0.7"));

        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/decisions"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        return JSON.readTree(response.body());
    }
}
