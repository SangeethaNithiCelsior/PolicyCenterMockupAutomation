package com.example.webapp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class AgentWebServer {

    static final int PORT = 8080;
    static final String MANUAL_TEST_CASES_DIR = "manual-test-cases";
    static final ObjectMapper JSON = new ObjectMapper();

    static final List<String> logBuffer = new CopyOnWriteArrayList<>();
    static volatile boolean isRunning = false;
    static volatile String currentStatus = "idle";
    static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", exchange -> {
            if (!exchange.getRequestURI().getPath().equals("/")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            new StaticHandler().handle(exchange);
        });
        server.createContext("/api/test-cases",      new TestCasesHandler());
        server.createContext("/api/file",             new FileContentHandler());
        server.createContext("/api/save",             new SaveFileHandler());
        server.createContext("/api/generate",         new GenerateHandler());
        server.createContext("/api/run-tests",        new RunTestsHandler());
        server.createContext("/api/run-test",         new RunSingleTestHandler());
        server.createContext("/api/generated-tests",  new GeneratedTestsHandler());
        server.createContext("/api/log",              new LogHandler());
        server.createContext("/api/status",           new StatusHandler());
        server.createContext("/api/clear-log",        new ClearLogHandler());

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        String url = "http://localhost:" + PORT;
        System.out.println("=========================================");
        System.out.println("  Automation Agent Web UI");
        System.out.println("  Open your browser at: " + url);
        System.out.println("=========================================");
        System.out.println("Press Ctrl+C to stop.");

        // Register shutdown hook for clean stop
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down Automation Agent Web Server...");
            server.stop(1);
            executor.shutdownNow();
        }));

        // Try to open the browser automatically
        try {
            String os = System.getProperty("os.name").toLowerCase();
            ProcessBuilder pb;
            if (os.contains("win")) {
                pb = new ProcessBuilder("cmd", "/c", "start", url);
            } else if (os.contains("mac")) {
                pb = new ProcessBuilder("open", url);
            } else {
                pb = new ProcessBuilder("xdg-open", url);
            }
            pb.start();
        } catch (Exception ignored) {
            // Browser open is best-effort
        }

        // Block the main thread so the JVM stays alive (HttpServer uses daemon threads)
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ─── Handlers ────────────────────────────────────────────────────────────

    /** Serve the embedded HTML page */
    static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            InputStream is = AgentWebServer.class.getResourceAsStream("/webapp/index.html");
            if (is == null) {
                byte[] err = "UI resource not found. Check build.".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, err.length);
                exchange.getResponseBody().write(err);
                exchange.getResponseBody().close();
                return;
            }
            byte[] content = is.readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
            exchange.getResponseBody().close();
        }
    }

    /** GET /api/test-cases → JSON array of .txt filenames */
    static class TestCasesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            Path dir = Path.of(MANUAL_TEST_CASES_DIR);
            List<String> files = new ArrayList<>();
            if (Files.isDirectory(dir)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.txt")) {
                    for (Path p : stream) {
                        files.add(p.getFileName().toString());
                    }
                }
            }
            Collections.sort(files);
            sendJson(exchange, 200, JSON.writeValueAsString(files));
        }
    }

    /** GET /api/file?name=xxx → file content as plain text */
    static class FileContentHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            String name = extractParam(exchange.getRequestURI().getQuery(), "name");
            if (!isSafeFileName(name)) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            Path file = Path.of(MANUAL_TEST_CASES_DIR, name);
            if (Files.notExists(file)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] content = Files.readAllBytes(file);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
            exchange.getResponseBody().close();
        }
    }

    /** POST /api/save → body: {"name": "xxx.txt", "content": "..."} */
    static class SaveFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            @SuppressWarnings("unchecked")
            Map<String, String> body = JSON.readValue(exchange.getRequestBody(), Map.class);
            String name    = body.get("name");
            String content = body.get("content");

            if (name == null || content == null) {
                sendJson(exchange, 400, "{\"error\":\"Missing name or content\"}");
                return;
            }
            // sanitize: allow alphanumeric, spaces, dots, dashes, underscores only
            name = name.replaceAll("[^\\w\\s.\\-]", "_").trim();
            if (!name.endsWith(".txt")) name = name + ".txt";
            if (name.contains("..")) {
                sendJson(exchange, 400, "{\"error\":\"Invalid file name\"}");
                return;
            }

            Path dir = Path.of(MANUAL_TEST_CASES_DIR);
            Files.createDirectories(dir);
            Path target = dir.resolve(name);
            Files.writeString(target, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            sendJson(exchange, 200, "{\"success\":true,\"name\":\"" + escapeJson(name) + "\"}");
        }
    }

    /** POST /api/generate → body: {"file": "xxx.txt"} */
    static class GenerateHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            if (isRunning) {
                sendJson(exchange, 409, "{\"error\":\"Another operation is in progress\"}");
                return;
            }
            @SuppressWarnings("unchecked")
            Map<String, String> body = JSON.readValue(exchange.getRequestBody(), Map.class);
            String file = body.get("file");
            if (!isSafeFileName(file)) {
                sendJson(exchange, 400, "{\"error\":\"Invalid file name\"}");
                return;
            }

            logBuffer.clear();
            isRunning = true;
            currentStatus = "generating";

            // Pass file path as a separate JVM argument to avoid Maven splitting on spaces
            String filePath = MANUAL_TEST_CASES_DIR + File.separator + file;
            executor.submit(() -> runJava(
                    "com.example.automationagent.AutomationAgentRunner",
                    new String[]{filePath}));

            sendJson(exchange, 202, "{\"started\":true}");
        }
    }

    /** POST /api/run-tests */
    static class RunTestsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            if (isRunning) {
                sendJson(exchange, 409, "{\"error\":\"Another operation is in progress\"}");
                return;
            }
            logBuffer.clear();
            isRunning = true;
            currentStatus = "running";

            executor.submit(() -> runMaven(new String[]{"test"}, "run-tests"));
            sendJson(exchange, 202, "{\"started\":true}");
        }
    }

    /**
     * GET /api/generated-tests → JSON array of simple class names (no .java)
     * that exist in src/test/java/com/example/tests/
     */
    static class GeneratedTestsHandler implements HttpHandler {
        static final Path TESTS_DIR = Path.of("src/test/java/com/example/tests");
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            List<String> classes = new ArrayList<>();
            if (Files.isDirectory(TESTS_DIR)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(TESTS_DIR, "*.java")) {
                    for (Path p : stream) {
                        String name = p.getFileName().toString();
                        // Exclude framework base classes
                        if (!name.equals("BaseTest.java")) {
                            classes.add(name.replace(".java", ""));
                        }
                    }
                }
            }
            Collections.sort(classes);
            sendJson(exchange, 200, JSON.writeValueAsString(classes));
        }
    }

    /**
     * POST /api/run-test → body: {"className": "SomeTest"}
     *
     * Security: the className is validated against files that physically exist
     * in src/test/java/com/example/tests/ before any execution is triggered.
     * No user-supplied string is ever passed unsanitised to a shell or class-loader.
     */
    static class RunSingleTestHandler implements HttpHandler {
        static final Path TESTS_DIR = Path.of("src/test/java/com/example/tests");
        static final String ALLOWED_CLASS_PATTERN = "^[A-Za-z][A-Za-z0-9_]*Test$";

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            if (isRunning) {
                sendJson(exchange, 409, "{\"error\":\"Another operation is in progress\"}");
                return;
            }

            @SuppressWarnings("unchecked")
            Map<String, String> body = JSON.readValue(exchange.getRequestBody(), Map.class);
            String className = body.get("className");

            // 1. Syntax guard: only [A-Za-z0-9_] ending in "Test"
            if (className == null || !className.matches(ALLOWED_CLASS_PATTERN)) {
                sendJson(exchange, 400, "{\"error\":\"Invalid class name\"}");
                return;
            }

            // 2. Existence guard: the .java file must actually exist on disk
            Path javaFile = TESTS_DIR.resolve(className + ".java");
            if (Files.notExists(javaFile)) {
                sendJson(exchange, 404, "{\"error\":\"Test class not found: " + escapeJson(className) + "\"}");
                return;
            }

            logBuffer.clear();
            isRunning = true;
            currentStatus = "running";

            // Run: mvn test -Dtest=<className> -pl . (fully-qualified class in our package)
            String fqcn = "com.example.tests." + className;
            executor.submit(() -> runMaven(
                    new String[]{"test", "-Dtest=" + fqcn, "-DfailIfNoTests=false"},
                    "run-test"));

            sendJson(exchange, 202, "{\"started\":true,\"className\":\"" + escapeJson(className) + "\"}");
        }
    }

    /** GET /api/log?from=N → {"lines":[...], "total":N, "status":"..."} */
    static class LogHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            String fromStr = extractParam(exchange.getRequestURI().getQuery(), "from");
            int from = 0;
            try { if (fromStr != null) from = Integer.parseInt(fromStr); } catch (NumberFormatException ignored) {}

            int size = logBuffer.size();
            List<String> lines = (from < size)
                    ? new ArrayList<>(logBuffer.subList(from, size))
                    : Collections.emptyList();

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("lines",  lines);
            resp.put("total",  size);
            resp.put("status", currentStatus);
            sendJson(exchange, 200, JSON.writeValueAsString(resp));
        }
    }

    /** GET /api/status */
    static class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            sendJson(exchange, 200,
                    "{\"status\":\"" + currentStatus + "\",\"running\":" + isRunning + "}");
        }
    }

    /** POST /api/clear-log */
    static class ClearLogHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if (handleOptions(exchange)) return;
            logBuffer.clear();
            currentStatus = "idle";
            sendJson(exchange, 200, "{\"cleared\":true}");
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    /**
     * Runs a class from the same JAR as a child java process.
     * Passes each element of extraArgs as a separate argument — no space-splitting.
     */
    static void runJava(String mainClass, String[] extraArgs) {
        try {
            String javaExe = ProcessHandle.current().info().command().orElse("java");
            String jarPath = new File(
                    AgentWebServer.class.getProtectionDomain()
                            .getCodeSource().getLocation().toURI()).getAbsolutePath();

            List<String> cmd = new ArrayList<>();
            cmd.add(javaExe);
            cmd.add("-cp");
            cmd.add(jarPath);
            cmd.add(mainClass);
            cmd.addAll(Arrays.asList(extraArgs));

            logBuffer.add("► Running: java " + mainClass);
            for (String a : extraArgs) logBuffer.add("  arg: " + a);
            logBuffer.add("  Working directory: " + new File(".").getAbsolutePath());
            logBuffer.add("");

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.directory(new File(System.getProperty("user.dir")));

            String openAiKey = System.getenv("OPENAI_API_KEY");
            if (openAiKey != null && !openAiKey.isBlank()) {
                pb.environment().put("OPENAI_API_KEY", openAiKey);
            }

            Process process = pb.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    logBuffer.add(line);
                }
            }
            int exitCode = process.waitFor();
            logBuffer.add("");
            if (exitCode == 0) {
                logBuffer.add("\u2714 Finished successfully (exit code 0)");
                currentStatus = "success";
            } else {
                logBuffer.add("\u2718 Finished with errors (exit code " + exitCode + ")");
                currentStatus = "failed";
            }
        } catch (Exception e) {
            logBuffer.add("[ERROR] " + e.getClass().getSimpleName() + ": " + e.getMessage());
            currentStatus = "failed";
        } finally {
            isRunning = false;
        }
    }

    static void runMaven(String[] mavenArgs, String operation) {
        try {
            boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
            List<String> cmd = new ArrayList<>();
            if (isWindows) {
                cmd.add("cmd");
                cmd.add("/c");
                cmd.add("mvn");
            } else {
                cmd.add("mvn");
            }
            cmd.addAll(Arrays.asList(mavenArgs));

            logBuffer.add("► Running: mvn " + String.join(" ", mavenArgs));
            logBuffer.add("  Working directory: " + new File(".").getAbsolutePath());
            logBuffer.add("");

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.directory(new File(System.getProperty("user.dir")));

            // Forward OPENAI_API_KEY if set
            String openAiKey = System.getenv("OPENAI_API_KEY");
            if (openAiKey != null && !openAiKey.isBlank()) {
                pb.environment().put("OPENAI_API_KEY", openAiKey);
            }

            Process process = pb.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    logBuffer.add(line);
                }
            }
            int exitCode = process.waitFor();
            logBuffer.add("");
            if (exitCode == 0) {
                logBuffer.add("✔ Finished successfully (exit code 0)");
                currentStatus = "success";
            } else {
                logBuffer.add("✘ Finished with errors (exit code " + exitCode + ")");
                currentStatus = "failed";
            }
        } catch (Exception e) {
            logBuffer.add("[ERROR] " + e.getClass().getSimpleName() + ": " + e.getMessage());
            currentStatus = "failed";
        } finally {
            isRunning = false;
        }
    }

    static void sendJson(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    /** Returns true if the request was an OPTIONS preflight (already responded). */
    static boolean handleOptions(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    static boolean isSafeFileName(String name) {
        if (name == null || name.isBlank()) return false;
        if (name.contains("..") || name.contains("/") || name.contains("\\")) return false;
        return name.matches("[\\w\\s.\\-]+\\.txt");
    }

    static String extractParam(String query, String key) {
        if (query == null) return null;
        for (String part : query.split("&")) {
            if (part.startsWith(key + "=")) {
                try {
                    return URLDecoder.decode(part.substring(key.length() + 1), StandardCharsets.UTF_8);
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }

    static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
