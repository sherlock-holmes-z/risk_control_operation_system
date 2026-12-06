package com.riskcontrol.gateway;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 网关的对外契约：决策 API 的请求经网关进入，按路径转给决策服务，响应原样回给调用方。
 *
 * <p>下游用 {@link StubDownstream} 而非真实决策服务——这条测试验的是「转发」，
 * 不是决策结果；决策结果由决策服务自己的契约测试负责。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTest {

    private static final String DOWNSTREAM_BODY = """
            {"decisionId":"stub-decision","disposition":"PASS","hits":[]}""";

    private static StubDownstream downstream;

    @LocalServerPort
    private int port;

    private static synchronized StubDownstream downstream() throws IOException {
        if (downstream == null) {
            downstream = StubDownstream.start(DOWNSTREAM_BODY);
        }
        return downstream;
    }

    @DynamicPropertySource
    static void routeToStub(DynamicPropertyRegistry registry) {
        registry.add("DECISION_SERVICE_URI", () -> {
            try {
                return "http://localhost:" + downstream().port();
            } catch (IOException e) {
                throw new IllegalStateException("假下游启动失败", e);
            }
        });
    }

    @AfterAll
    static void stopDownstream() {
        if (downstream != null) {
            downstream.close();
        }
    }

    @Test
    void forwardsDecisionRequestToDecisionService() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/decisions"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"scenario":"TRANSFER","features":{"amount":120000}}"""))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body().trim()).isEqualTo(DOWNSTREAM_BODY);
        assertThat(downstream().lastMethod()).isEqualTo("POST");
        assertThat(downstream().lastPath()).isEqualTo("/api/v1/decisions");
    }
}
