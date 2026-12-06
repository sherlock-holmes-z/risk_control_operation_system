package com.riskcontrol.gateway;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 被测网关背后的假下游：只做两件事——记下收到的请求，回一段固定 JSON。
 *
 * <p>用 JDK 自带的 HttpServer，测试不引入任何 mock 框架。
 */
final class StubDownstream implements AutoCloseable {

    private final HttpServer server;
    private final AtomicReference<String> lastMethod = new AtomicReference<>();
    private final AtomicReference<String> lastPath = new AtomicReference<>();

    private StubDownstream(HttpServer server) {
        this.server = server;
    }

    static StubDownstream start(String responseBody) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        StubDownstream stub = new StubDownstream(server);
        server.createContext("/", exchange -> {
            stub.lastMethod.set(exchange.getRequestMethod());
            stub.lastPath.set(exchange.getRequestURI().getPath());
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return stub;
    }

    int port() {
        return server.getAddress().getPort();
    }

    String lastMethod() {
        return lastMethod.get();
    }

    String lastPath() {
        return lastPath.get();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
