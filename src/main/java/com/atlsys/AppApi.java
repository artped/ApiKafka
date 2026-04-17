
package com.atlsys;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;


public class AppApi
{
    private static final String JSON_CONTENT_TYPE = "application/json; charset=utf-8";
    private static final String HELLO_PATH = "/api/hello";

    public static void main( String[] args ) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext(HELLO_PATH, new HelloHandler());

        server.setExecutor(null); // Executor padrão
        server.start();

        System.out.println("Servidor iniciado na porta 8080...");
    }

    static void writeJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", JSON_CONTENT_TYPE);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static class HelloHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                // HttpServer contexts use prefix matching; enforce exact path.
                String path = exchange.getRequestURI().getPath();
                if (!HELLO_PATH.equals(path)) {
                    writeJson(exchange, 404, "{\"error\":\"Not Found\"}");
                    return;
                }

                String method = exchange.getRequestMethod();
                if (!"GET".equals(method) && !"HEAD".equals(method)) {
                    exchange.getResponseHeaders().set("Allow", "GET, HEAD");
                    writeJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                    return;
                }

                String response = "{\"message\":\"Olá, mundo!\"}";
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", JSON_CONTENT_TYPE);

                if ("HEAD".equals(method)) {
                    // HEAD must not include a body; -1 signals no response body.
                    exchange.getResponseHeaders().set("Content-Length", Integer.toString(bytes.length));
                    exchange.sendResponseHeaders(200, -1);
                    exchange.close();
                    return;
                }

                exchange.sendResponseHeaders(200, bytes.length);
                System.out.println("Recebi uma requisição");
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } catch (RuntimeException e) {
                System.err.println("Erro ao processar requisição: " + e.getMessage());
                try {
                    writeJson(exchange, 500, "{\"error\":\"Internal Server Error\"}");
                } catch (IOException ignored) {
                    // Already failed; nothing else we can do.
                } finally {
                    exchange.close();
                }
            }
        }
    }
}
