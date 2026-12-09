import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Universiti Malaya - Fundamentals of Programming (FOP) Project
 * Track 5: Business & Productivity — Campus Food-Stall Ordering System (KafeUM)
 * AI Advisor Integration: Powered by ILMUcode API (Supported by ILMUcode)
 */
public class Main {

    public static void main(String[] args) throws IOException {
        int port = 8080;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            port = Integer.parseInt(envPort.trim());
        }

        StallManager manager = new StallManager();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new FrontendHandler());
        server.createContext("/api/state", new StateHandler(manager));
        server.createContext("/api/login", new LoginHandler(manager));
        server.createContext("/api/menu/add", new AddMenuHandler(manager));
        server.createContext("/api/menu/restock", new RestockMenuHandler(manager));
        server.createContext("/api/menu/delete", new DeleteMenuHandler(manager));
        server.createContext("/api/orders/place", new PlaceOrderHandler(manager));
        server.createContext("/api/orders/status", new OrderStatusHandler(manager));
        server.createContext("/api/reviews/add", new AddReviewHandler(manager));
        server.createContext("/api/reset", new ResetHandler(manager));
        server.createContext("/api/ai-advise", new AiAdvisorHandler());
        server.createContext("/api/log-ai", new LogAiHandler());
        server.createContext("/api/export-data", new ExportDataHandler());

        server.setExecutor(null);
        server.start();

        System.out.println("====================================================");
        System.out.println(" KafeUM Java Backend Running on Port: " + port);
        System.out.println(" Open in browser: http://localhost:" + port);
        System.out.println(" Loaded: " + manager.getMenuCount() + " menu items, "
                + manager.getOrderCount() + " orders, " + manager.getReviewCount() + " reviews.");
        System.out.println("====================================================");
    }

    // =========================================================================
    // HTTP HANDLERS (CONNECTING HTML/JS FRONTEND TO JAVA BACKEND)
    // =========================================================================

    static class FrontendHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (!path.equals("/") && !path.equals("/index.html")) {
                sendText(exchange, 404, "Not Found");
                return;
            }
            File htmlFile = new File("index.html");
            if (!htmlFile.exists()) {
                sendText(exchange, 404, "index.html not found in project root directory.");
                return;
            }
            byte[] bytes = Files.readAllBytes(htmlFile.toPath());
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    static class StateHandler implements HttpHandler {
        private final StallManager manager;

        StateHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            sendJson(exchange, 200, manager.buildFullStateJson());
        }
    }

    static class LoginHandler implements HttpHandler {
        private final StallManager manager;

        LoginHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String id = getFormParam(body, "id");
            String password = getFormParam(body, "password");

            try {
                UserAccount user = manager.authenticateUser(id, password);
                sendJson(exchange, 200, "{\"ok\":true,\"user\":" + user.toJson() + "}");
            } catch (InvalidLoginException ex) {
                sendExceptionJson(exchange, "InvalidLoginException", ex.getMessage());
            }
        }
    }

    static class AddMenuHandler implements HttpHandler {
        private final StallManager manager;

        AddMenuHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String cafe = getFormParam(body, "cafe");
            String subclass = getFormParam(body, "subclass");
            String name = getFormParam(body, "name");
            String priceStr = getFormParam(body, "price");
            String stockStr = getFormParam(body, "stock");
            String extra = getFormParam(body, "extra");

            try {
                double price = Double.parseDouble(priceStr);
                int stock = Integer.parseInt(stockStr);
                MenuItem created = manager.addMenuItem(cafe, subclass, name, price, stock, extra);
                sendJson(exchange, 200, "{\"ok\":true,\"item\":" + created.toJson() + "}");
            } catch (NumberFormatException nfe) {
                sendExceptionJson(exchange, "InvalidMenuPriceException", "Price and stock must be valid numbers.");
            } catch (InvalidMenuPriceException ex) {
                sendExceptionJson(exchange, "InvalidMenuPriceException", ex.getMessage());
            } catch (InvalidOrderQuantityException ex) {
                sendExceptionJson(exchange, "InvalidOrderQuantityException", ex.getMessage());
            } catch (StorageCapacityException ex) {
                sendExceptionJson(exchange, "StorageCapacityException", ex.getMessage());
            }
        }
    }

    static class RestockMenuHandler implements HttpHandler {
        private final StallManager manager;

        RestockMenuHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String menuId = getFormParam(body, "menuId");
            manager.restockItem(menuId, 5);
            sendJson(exchange, 200, "{\"ok\":true}");
        }
    }

    static class DeleteMenuHandler implements HttpHandler {
        private final StallManager manager;

        DeleteMenuHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String menuId = getFormParam(body, "menuId");
            manager.deleteMenuItem(menuId);
            sendJson(exchange, 200, "{\"ok\":true}");
        }
    }

    static class PlaceOrderHandler implements HttpHandler {
        private final StallManager manager;

        PlaceOrderHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String matric = getFormParam(body, "matric");
            String itemsEncoded = getFormParam(body, "items"); // Format: M101:2,M103:1
            boolean subsidy = "true".equalsIgnoreCase(getFormParam(body, "subsidy"));

            try {
                String createdJson = manager.placeOrdersFromCart(matric, itemsEncoded, subsidy);
                sendJson(exchange, 200, "{\"ok\":true,\"createdOrders\":" + createdJson + "}");
            } catch (OutOfStockException ex) {
                sendExceptionJson(exchange, "OutOfStockException", ex.getMessage());
            } catch (InvalidOrderQuantityException ex) {
                sendExceptionJson(exchange, "InvalidOrderQuantityException", ex.getMessage());
            }
        }
    }

    static class OrderStatusHandler implements HttpHandler {
        private final StallManager manager;

        OrderStatusHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String orderId = getFormParam(body, "orderId");
            String status = getFormParam(body, "status");
            manager.updateOrderStatus(orderId, status);
            sendJson(exchange, 200, "{\"ok\":true}");
        }
    }

    static class AddReviewHandler implements HttpHandler {
        private final StallManager manager;

        AddReviewHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String cafe = getFormParam(body, "cafe");
            String matric = getFormParam(body, "matric");
            int stars = 5;
            try {
                stars = Integer.parseInt(getFormParam(body, "stars"));
            } catch (NumberFormatException ignored) {
            }
            String comment = getFormParam(body, "comment");

            Review rev = manager.addReview(cafe, matric, stars, comment);
            sendJson(exchange, 200, "{\"ok\":true,\"review\":" + rev.toJson() + "}");
        }
    }

    static class ResetHandler implements HttpHandler {
        private final StallManager manager;

        ResetHandler(StallManager manager) {
            this.manager = manager;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            manager.resetToDefaultSeedData();
            sendJson(exchange, 200, "{\"ok\":true}");
        }
    }

    // =========================================================================
    // ILMUCODE API SERVER-SIDE PROXY & AI LOGGING (SUPPORTED BY ILMUCODE)
    // =========================================================================

    static class AiAdvisorHandler implements HttpHandler {
        private static final String DEFAULT_ILMUCODE_KEY = "sk-ebe4ac2723df8d1ff03fc7bf1279b45a6488b7818770ce32";

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String prompt = getFormParam(body, "prompt").trim();
            String fallbackReply = getFormParam(body, "fallbackReply").trim();

            String apiKey = System.getenv("ILMUCODE_API_KEY");
            if (apiKey == null || apiKey.trim().isEmpty()) {
                apiKey = DEFAULT_ILMUCODE_KEY;
            } else {
                apiKey = apiKey.trim();
            }

            String[] endpoints = buildCandidateEndpoints();
            String[] defaultModels = new String[]{"ilmu-trial", "ilmu-1", "ilmu-0.1"};

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            String liveReply = null;
            String usedModel = "";
            String lastError = "ILMUcode endpoint unreachable";

            for (int e = 0; e < endpoints.length && liveReply == null; e++) {
                String chatUrl = endpoints[e];
                String discoveredModel = discoverFirstModel(client, chatUrl, apiKey);

                String[] modelsToTry;
                if (discoveredModel != null && !discoveredModel.isEmpty()) {
                    modelsToTry = new String[]{discoveredModel, "ilmu-trial", "ilmu-1"};
                } else {
                    modelsToTry = defaultModels;
                }

                for (int m = 0; m < modelsToTry.length; m++) {
                    String modelName = modelsToTry[m];
                    try {
                        String jsonPayload = "{"
                                + "\"model\":\"" + escapeJson(modelName) + "\","
                                + "\"messages\":["
                                + "{\"role\":\"system\",\"content\":\"You are the KafeUM Campus Food-Stall AI Advisor at Universiti Malaya, powered by ILMUcode API. Be concise, practical, and accurate with Malaysian Ringgit (RM) figures.\"},"
                                + "{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}"
                                + "],"
                                + "\"temperature\":0.6,"
                                + "\"max_tokens\":320"
                                + "}";

                        HttpRequest req = HttpRequest.newBuilder()
                                .uri(URI.create(chatUrl))
                                .timeout(Duration.ofSeconds(20))
                                .header("Content-Type", "application/json")
                                .header("Authorization", "Bearer " + apiKey)
                                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                                .build();

                        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                            String extracted = extractAssistantContent(resp.body());
                            if (extracted != null && !extracted.trim().isEmpty()) {
                                liveReply = extracted.trim();
                                usedModel = modelName;
                                break;
                            } else {
                                lastError = "Empty response content from " + modelName;
                            }
                        } else {
                            lastError = "HTTP " + resp.statusCode() + " (" + modelName + ")";
                        }
                    } catch (Exception ex) {
                        lastError = ex.getClass().getSimpleName() + ": " + ex.getMessage();
                    }
                }
            }

            if (liveReply != null) {
                appendAiInteractionLog("ILMUcode API (" + usedModel + ")", prompt, liveReply);
                String respJson = "{"
                        + "\"ok\":true,"
                        + "\"mode\":\"ONLINE_ILMUCODE\","
                        + "\"model\":\"" + escapeJson(usedModel) + "\","
                        + "\"reply\":\"" + escapeJson(liveReply) + "\""
                        + "}";
                sendJson(exchange, 200, respJson);
            } else {
                String loggedFallback = fallbackReply.isEmpty()
                        ? "Offline Java Statistical Engine fallback triggered (" + lastError + ")"
                        : fallbackReply;
                appendAiInteractionLog("Offline Java Engine (" + lastError + ")", prompt, loggedFallback);
                String respJson = "{"
                        + "\"ok\":true,"
                        + "\"mode\":\"OFFLINE_FALLBACK\","
                        + "\"reason\":\"" + escapeJson(lastError) + "\""
                        + "}";
                sendJson(exchange, 200, respJson);
            }
        }

        private String[] buildCandidateEndpoints() {
            String customUrl = System.getenv("ILMUCODE_API_URL");
            if (customUrl != null && !customUrl.trim().isEmpty()) {
                String trimmed = customUrl.trim();
                if (!trimmed.endsWith("/chat/completions")) {
                    trimmed = trimmed.endsWith("/") ? trimmed + "chat/completions" : trimmed + "/chat/completions";
                }
                return new String[]{
                        trimmed,
                        "https://api.ytlailabs.tech/v1/chat/completions",
                        "https://api.ytlailabs.tech/ilmu/v1/chat/completions",
                        "https://api.ilmucode.my/v1/chat/completions"
                };
            }
            return new String[]{
                    "https://api.ytlailabs.tech/v1/chat/completions",
                    "https://api.ytlailabs.tech/ilmu/v1/chat/completions",
                    "https://api.ilmucode.my/v1/chat/completions"
            };
        }

        private String discoverFirstModel(HttpClient client, String chatUrl, String apiKey) {
            try {
                String modelsUrl = chatUrl.replace("/chat/completions", "/models");
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(modelsUrl))
                        .timeout(Duration.ofSeconds(6))
                        .header("Authorization", "Bearer " + apiKey)
                        .GET()
                        .build();
                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    return extractJsonStringValue(resp.body(), "id");
                }
            } catch (Exception ignored) {
            }
            return null;
        }
    }

    static synchronized void appendAiInteractionLog(String source, String prompt, String reply) {
        String cleanPrompt = (prompt == null ? "" : prompt).replace("\n", " ").replace("\r", " ").trim();
        String cleanReply = (reply == null ? "" : reply).replace("\n", " ").replace("\r", " ").trim();
        String timestamp = java.time.LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        new File("data").mkdirs();
        try (PrintWriter pw = new PrintWriter(new FileWriter("data/ai_log.txt", true))) {
            pw.println("[" + timestamp + "] [" + source + "]");
            pw.println("PROMPT: " + cleanPrompt);
            pw.println("AI REPLY: " + cleanReply);
            pw.println();
        } catch (IOException e) {
            System.err.println("Error writing data/ai_log.txt: " + e.getMessage());
        }
    }

    static String extractAssistantContent(String json) {
        if (json == null) return null;
        int msgIdx = json.indexOf("\"message\"");
        String searchArea = (msgIdx != -1) ? json.substring(msgIdx) : json;
        return extractJsonStringValue(searchArea, "content");
    }

    static String extractJsonStringValue(String json, String key) {
        if (json == null) return null;
        String keyToken = "\"" + key + "\"";
        int keyPos = json.indexOf(keyToken);
        if (keyPos == -1) return null;
        int colonPos = json.indexOf(':', keyPos + keyToken.length());
        if (colonPos == -1) return null;
        int quoteStart = json.indexOf('"', colonPos + 1);
        if (quoteStart == -1) return null;

        StringBuilder sb = new StringBuilder();
        boolean escape = false;
        for (int i = quoteStart + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escape) {
                switch (c) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    default: sb.append(c);
                }
                escape = false;
            } else if (c == '\\') {
                escape = true;
            } else if (c == '"') {
                return sb.toString();
            } else {
                sb.append(c);
            }
        }
        return null;
    }

    static class LogAiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String body = readBody(exchange);
            String prompt = getFormParam(body, "prompt");
            String reply = getFormParam(body, "reply");
            appendAiInteractionLog("ILMUcode / KafeUM Advisor", prompt, reply);
            sendJson(exchange, 200, "{\"ok\":true}");
        }
    }

    static class ExportDataHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendCorsPreflight(exchange);
                return;
            }
            String query = exchange.getRequestURI().getQuery();
            String fileName = "ai_log.txt";
            if (query != null && query.startsWith("file=")) {
                String requested = query.substring(5).trim();
                if (requested.equals("users.txt") || requested.equals("menu.txt")
                        || requested.equals("orders.txt") || requested.equals("reviews.txt")
                        || requested.equals("ai_log.txt")) {
                    fileName = requested;
                }
            }
            File file = new File("data/" + fileName);
            String content = file.exists()
                    ? Files.readString(file.toPath(), StandardCharsets.UTF_8)
                    : "# data/" + fileName + " has no entries yet.\n";

            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    // =========================================================================
    // HTTP UTILITY HELPERS
    // =========================================================================

    static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static String getFormParam(String body, String targetKey) {
        if (body == null || body.isEmpty()) return "";
        String[] pairs = body.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String[] kv = pairs[i].split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            if (key.equals(targetKey)) {
                return kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            }
        }
        return "";
    }

    static void sendCorsPreflight(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(204, -1);
    }

    static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static void sendExceptionJson(HttpExchange exchange, String exceptionClass, String message) throws IOException {
        String payload = "{\"ok\":false,\"error\":\"" + escapeJson(exceptionClass)
                + "\",\"message\":\"" + escapeJson(message) + "\"}";
        sendJson(exchange, 400, payload);
    }

    static void sendText(HttpExchange exchange, int statusCode, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static String escapeJson(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"':  sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }
}

// =============================================================================
// CUSTOM EXCEPTION CLASSES 
// =============================================================================

class InvalidLoginException extends Exception {
    public InvalidLoginException(String message) {
        super(message);
    }
}

class OutOfStockException extends Exception {
    public OutOfStockException(String message) {
        super(message);
    }
}

class InvalidOrderQuantityException extends Exception {
    public InvalidOrderQuantityException(String message) {
        super(message);
    }
}

class InvalidMenuPriceException extends Exception {
    public InvalidMenuPriceException(String message) {
        super(message);
    }
}

class StorageCapacityException extends Exception {
    public StorageCapacityException(String message) {
        super(message);
    }
}

// =============================================================================
// INHERITANCE & POLYMORPHISM HIERARCHY 
// =============================================================================

abstract class MenuItem {
    protected String id;
    protected String cafe;
    protected String name;
    protected double price;
    protected int stock;
    protected int soldCount;
    protected String extraAttribute;

    public MenuItem(String id, String cafe, String name, double price, int stock, int soldCount, String extraAttribute) {
        this.id = id;
        this.cafe = cafe;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.soldCount = soldCount;
        this.extraAttribute = extraAttribute;
    }

    // FATIH @LUAERVE-on github was here! Two days before submitting the project! ps: we've just finished coding at he&she coffee kk12 //
    
    // Polymorphic methods overridden by subclasses
    public abstract String getSubclassName();
    public abstract int getEstimatedPrepMinutes();
    public abstract double getEffectiveUnitPrice();

    public String toFileLine() {
        return getSubclassName() + " | " + id + " | " + cafe + " | " + name + " | "
                + String.format("%.2f", price) + " | " + stock + " | " + soldCount + " | " + extraAttribute;
    }

    public String toJson() {
        return "{"
                + "\"id\":\"" + Main.escapeJson(id) + "\","
                + "\"cafe\":\"" + Main.escapeJson(cafe) + "\","
                + "\"subclass\":\"" + Main.escapeJson(getSubclassName()) + "\","
                + "\"name\":\"" + Main.escapeJson(name) + "\","
                + "\"price\":" + String.format("%.2f", price) + ","
                + "\"stock\":" + stock + ","
                + "\"soldCount\":" + soldCount + ","
                + "\"extra\":\"" + Main.escapeJson(extraAttribute) + "\","
                + "\"prepMins\":" + getEstimatedPrepMinutes()
                + "}";
    }
}

class FoodItem extends MenuItem {
    public FoodItem(String id, String cafe, String name, double price, int stock, int soldCount, String spiceLevel) {
        super(id, cafe, name, price, stock, soldCount, spiceLevel);
    }

    @Override
    public String getSubclassName() {
        return "FoodItem";
    }

    @Override
    public int getEstimatedPrepMinutes() {
        return 7;
    }

    @Override
    public double getEffectiveUnitPrice() {
        return price;
    }
}

class BeverageItem extends MenuItem {
    public BeverageItem(String id, String cafe, String name, double price, int stock, int soldCount, String servingTemp) {
        super(id, cafe, name, price, stock, soldCount, servingTemp);
    }

    @Override
    public String getSubclassName() {
        return "BeverageItem";
    }

    @Override
    public int getEstimatedPrepMinutes() {
        return 2;
    }

    @Override
    public double getEffectiveUnitPrice() {
        return price;
    }
}

class ComboMeal extends MenuItem {
    public ComboMeal(String id, String cafe, String name, double price, int stock, int soldCount, String bundleSavings) {
        super(id, cafe, name, price, stock, soldCount, bundleSavings);
    }

    @Override
    public String getSubclassName() {
        return "ComboMeal";
    }

    @Override
    public int getEstimatedPrepMinutes() {
        return 8;
    }

    @Override
    public double getEffectiveUnitPrice() {
        return price;
    }
}

// =============================================================================
// DOMAIN ENTITY CLASSES (USER, ORDER, REVIEW)
// =============================================================================

class UserAccount {
    String role;
    String id;
    String name;
    String college;

    UserAccount(String role, String id, String name, String college) {
        this.role = role;
        this.id = id;
        this.name = name;
        this.college = college;
    }

    String toFileLine() {
        return role + " | " + id + " | " + name + " | " + college;
    }

    String toJson() {
        return "{"
                + "\"role\":\"" + Main.escapeJson(role) + "\","
                + "\"id\":\"" + Main.escapeJson(id) + "\","
                + "\"name\":\"" + Main.escapeJson(name) + "\","
                + "\"college\":\"" + Main.escapeJson(college) + "\""
                + "}";
    }
}

class Order {
    String orderId;
    String matric;
    String cafe;
    String itemsSummary;
    double total;
    String status;
    String timestamp;

    Order(String orderId, String matric, String cafe, String itemsSummary, double total, String status, String timestamp) {
        this.orderId = orderId;
        this.matric = matric;
        this.cafe = cafe;
        this.itemsSummary = itemsSummary;
        this.total = total;
        this.status = status;
        this.timestamp = timestamp;
    }

    String toFileLine() {
        return orderId + " | " + matric + " | " + cafe + " | " + itemsSummary + " | "
                + String.format("%.2f", total) + " | " + status + " | " + timestamp;
    }

    String toJson() {
        return "{"
                + "\"orderId\":\"" + Main.escapeJson(orderId) + "\","
                + "\"matric\":\"" + Main.escapeJson(matric) + "\","
                + "\"cafe\":\"" + Main.escapeJson(cafe) + "\","
                + "\"itemsSummary\":\"" + Main.escapeJson(itemsSummary) + "\","
                + "\"total\":" + String.format("%.2f", total) + ","
                + "\"status\":\"" + Main.escapeJson(status) + "\","
                + "\"timestamp\":\"" + Main.escapeJson(timestamp) + "\""
                + "}";
    }
}

class Review {
    String reviewId;
    String cafe;
    String matric;
    int stars;
    String comment;
    String date;

    Review(String reviewId, String cafe, String matric, int stars, String comment, String date) {
        this.reviewId = reviewId;
        this.cafe = cafe;
        this.matric = matric;
        this.stars = stars;
        this.comment = comment;
        this.date = date;
    }

    String toFileLine() {
        return reviewId + " | " + cafe + " | " + matric + " | " + stars + " | " + comment + " | " + date;
    }

    String toJson() {
        return "{"
                + "\"reviewId\":\"" + Main.escapeJson(reviewId) + "\","
                + "\"cafe\":\"" + Main.escapeJson(cafe) + "\","
                + "\"matric\":\"" + Main.escapeJson(matric) + "\","
                + "\"stars\":" + stars + ","
                + "\"comment\":\"" + Main.escapeJson(comment) + "\","
                + "\"date\":\"" + Main.escapeJson(date) + "\""
                + "}";
    }
}

// =============================================================================
// STALL MANAGER: PLAIN ARRAYS + COUNTERS + BUSINESS RULES + .TXT FILE I/O
// =============================================================================

class StallManager {
    private static final int MAX_PER_CAFE = 20;
    private static final String[] VALID_CAFES = {"KK4", "KK5", "KK7", "KK10", "KK11", "KK12"};

    // Plain Java Arrays + Integer Counters (NO ArrayList / HashMap)
    private UserAccount[] users = new UserAccount[150];
    private int userCount = 0;

    private MenuItem[] menuItems = new MenuItem[150];
    private int menuCount = 0;

    private Order[] orders = new Order[300];
    private int orderCount = 0;

    private Review[] reviews = new Review[300];
    private int reviewCount = 0;

    private static final String DATA_DIR = "data";
    private static final String USERS_FILE = DATA_DIR + "/users.txt";
    private static final String MENU_FILE = DATA_DIR + "/menu.txt";
    private static final String ORDERS_FILE = DATA_DIR + "/orders.txt";
    private static final String REVIEWS_FILE = DATA_DIR + "/reviews.txt";

    public StallManager() {
        new File(DATA_DIR).mkdirs();
        File uFile = new File(USERS_FILE);
        File mFile = new File(MENU_FILE);
        File oFile = new File(ORDERS_FILE);
        File rFile = new File(REVIEWS_FILE);

        if (uFile.exists() && mFile.exists() && oFile.exists() && rFile.exists()) {
            loadAllFromFiles();
        } else {
            resetToDefaultSeedData();
        }
    }

    public int getMenuCount() { return menuCount; }
    public int getOrderCount() { return orderCount; }
    public int getReviewCount() { return reviewCount; }

    private boolean isValidCafeCode(String code) {
        for (int i = 0; i < VALID_CAFES.length; i++) {
            if (VALID_CAFES[i].equalsIgnoreCase(code)) return true;
        }
        return false;
    }

    private MenuItem findMenuItemById(String id) {
        for (int i = 0; i < menuCount; i++) {
            if (menuItems[i].id.equalsIgnoreCase(id)) {
                return menuItems[i];
            }
        }
        return null;
    }

    private int countMenuItemsForCafe(String cafeCode) {
        int count = 0;
        for (int i = 0; i < menuCount; i++) {
            if (menuItems[i].cafe.equalsIgnoreCase(cafeCode)) {
                count++;
            }
        }
        return count;
    }

    // -------------------------------------------------------------------------
    // AUTHENTICATION BUSINESS RULES
    // -------------------------------------------------------------------------
    public synchronized UserAccount authenticateUser(String rawId, String password) throws InvalidLoginException {
        if (rawId == null || rawId.trim().isEmpty()) {
            throw new InvalidLoginException("Please enter your UM Matric Number (e.g., 25001263) or Stall Admin ID (e.g., admin_kafekk7).");
        }
        String trimmed = rawId.trim();
        String lower = trimmed.toLowerCase();

        if (lower.startsWith("admin_kafe")) {
            if (!lower.matches("^admin_kafe(kk\\d+)$")) {
                throw new InvalidLoginException("Admin username '" + trimmed + "' must include a valid Kolej Kediaman suffix (e.g., admin_kafekk7).");
            }
            String kkSuffix = lower.substring("admin_kafe".length()); // e.g., kk7
            String cafeCode = kkSuffix.toUpperCase();
            if (!isValidCafeCode(cafeCode)) {
                throw new InvalidLoginException("Kolej Kediaman '" + cafeCode + "' is not registered in KafeUM.");
            }
            String expectedPass = "password_kafe(" + kkSuffix + ")";
            if (password == null || !password.trim().equals(expectedPass)) {
                throw new InvalidLoginException("Authentication failed for " + lower + ". Expected password format: " + expectedPass);
            }

            for (int i = 0; i < userCount; i++) {
                if (users[i].id.equalsIgnoreCase(lower)) {
                    return users[i];
                }
            }
            UserAccount admin = new UserAccount("ADMIN", lower, "Stall Operator (" + cafeCode + ")", cafeCode);
            if (userCount < users.length) {
                users[userCount++] = admin;
                saveUsersFile();
            }
            return admin;
        }

        // Student Matric Validation (7 to 9 digits, optional /1 or /2)
        if (!trimmed.matches("^\\d{7,9}(/\\d)?$")) {
            throw new InvalidLoginException("Invalid UM Matric Number '" + trimmed + "'. Enter 7 to 9 digits (e.g., 25001263) or an admin_kafe account.");
        }

        for (int i = 0; i < userCount; i++) {
            if (users[i].id.equals(trimmed) && "STUDENT".equals(users[i].role)) {
                return users[i];
            }
        }
        UserAccount student = new UserAccount("STUDENT", trimmed, "UM Student " + trimmed, "KK7");
        if (userCount < users.length) {
            users[userCount++] = student;
            saveUsersFile();
        }
        return student;
    }

    // -------------------------------------------------------------------------
    // MENU MANAGEMENT (PLAIN ARRAYS + POLYMORPHIC SUBCLASSES)
    // -------------------------------------------------------------------------
    public synchronized MenuItem addMenuItem(String cafe, String subclass, String name, double price, int stock, String extra)
            throws InvalidMenuPriceException, InvalidOrderQuantityException, StorageCapacityException {

        String cafeCode = (cafe == null || cafe.isEmpty()) ? "KK7" : cafe.toUpperCase();
        if (countMenuItemsForCafe(cafeCode) >= MAX_PER_CAFE) {
            throw new StorageCapacityException("Plain array MenuItem[20] for " + cafeCode + " is full (20/20 slots). Delete an item first.");
        }
        if (price <= 0) {
            throw new InvalidMenuPriceException("Menu item price (RM " + String.format("%.2f", price) + ") must be greater than RM 0.00.");
        }
        if (stock < 0) {
            throw new InvalidOrderQuantityException("Initial stock cannot be negative.");
        }

        String newId = "M" + (700 + menuCount + 1);
        MenuItem item = createSubclassInstance(subclass, newId, cafeCode, name, price, stock, 0, extra);

        if (menuCount < menuItems.length) {
            menuItems[menuCount++] = item;
            saveMenuFile();
        }
        return item;
    }

    private MenuItem createSubclassInstance(String subclass, String id, String cafe, String name,
                                            double price, int stock, int soldCount, String extra) {
        if ("BeverageItem".equalsIgnoreCase(subclass)) {
            return new BeverageItem(id, cafe, name, price, stock, soldCount, extra);
        } else if ("ComboMeal".equalsIgnoreCase(subclass)) {
            return new ComboMeal(id, cafe, name, price, stock, soldCount, extra);
        }
        return new FoodItem(id, cafe, name, price, stock, soldCount, extra);
    }

    public synchronized void restockItem(String menuId, int amount) {
        MenuItem item = findMenuItemById(menuId);
        if (item != null) {
            item.stock += amount;
            saveMenuFile();
        }
    }

    public synchronized void deleteMenuItem(String menuId) {
        for (int i = 0; i < menuCount; i++) {
            if (menuItems[i].id.equalsIgnoreCase(menuId)) {
                // Shift remaining array elements left (FOP Plain Array Removal)
                for (int j = i; j < menuCount - 1; j++) {
                    menuItems[j] = menuItems[j + 1];
                }
                menuItems[menuCount - 1] = null;
                menuCount--;
                saveMenuFile();
                return;
            }
        }
    }

    // -------------------------------------------------------------------------
    // ORDER PLACEMENT & STATUS PROGRESSION
    // -------------------------------------------------------------------------
    public synchronized String placeOrdersFromCart(String matric, String itemsEncoded, boolean subsidy)
            throws OutOfStockException, InvalidOrderQuantityException {

        if (itemsEncoded == null || itemsEncoded.trim().isEmpty()) {
            throw new InvalidOrderQuantityException("Cannot place an empty order. Add at least 1 item to your tray.");
        }

        String[] tokens = itemsEncoded.split(",");
        MenuItem[] parsedItems = new MenuItem[tokens.length];
        int[] parsedQtys = new int[tokens.length];

        // 1. Validate all items & stock before mutating state
        for (int i = 0; i < tokens.length; i++) {
            String[] pair = tokens[i].split(":");
            String mId = pair[0].trim();
            int qty = Integer.parseInt(pair[1].trim());
            if (qty <= 0) {
                throw new InvalidOrderQuantityException("Order quantity must be at least 1.");
            }
            MenuItem item = findMenuItemById(mId);
            if (item == null || item.stock < qty) {
                String itemName = (item != null) ? item.name : mId;
                int avail = (item != null) ? item.stock : 0;
                throw new OutOfStockException("Insufficient stock for '" + itemName + "' (Requested: " + qty + ", Left: " + avail + ").");
            }
            parsedItems[i] = item;
            parsedQtys[i] = qty;
        }

        // 2. Group by cafe using fixed-size parallel arrays
        String[] cafeKeys = new String[VALID_CAFES.length];
        double[] cafeSubtotals = new double[VALID_CAFES.length];
        StringBuilder[] cafeSummaries = new StringBuilder[VALID_CAFES.length];
        int groupCount = 0;

        for (int i = 0; i < parsedItems.length; i++) {
            MenuItem item = parsedItems[i];
            int qty = parsedQtys[i];
            item.stock -= qty;
            item.soldCount += qty;

            int gIdx = -1;
            for (int g = 0; g < groupCount; g++) {
                if (cafeKeys[g].equals(item.cafe)) {
                    gIdx = g;
                    break;
                }
            }
            if (gIdx == -1) {
                gIdx = groupCount++;
                cafeKeys[gIdx] = item.cafe;
                cafeSubtotals[gIdx] = 0.0;
                cafeSummaries[gIdx] = new StringBuilder();
            }
            cafeSubtotals[gIdx] += item.getEffectiveUnitPrice() * qty;
            if (cafeSummaries[gIdx].length() > 0) {
                cafeSummaries[gIdx].append(", ");
            }
            cafeSummaries[gIdx].append(qty).append("x ").append(item.name);
        }

        String timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
        StringBuilder createdJson = new StringBuilder("[");

        for (int g = 0; g < groupCount; g++) {
            double finalTotal = subsidy ? cafeSubtotals[g] * 0.90 : cafeSubtotals[g];
            String ordId = "ORD-" + (1001 + orderCount);
            Order newOrder = new Order(
                    ordId,
                    matric,
                    cafeKeys[g],
                    cafeSummaries[g].toString(),
                    finalTotal,
                    "PREPARING",
                    timeNow
            );

            // Insert newest order at index 0 by shifting right
            if (orderCount < orders.length) {
                for (int k = orderCount; k > 0; k--) {
                    orders[k] = orders[k - 1];
                }
                orders[0] = newOrder;
                orderCount++;
            }

            if (g > 0) createdJson.append(",");
            createdJson.append(newOrder.toJson());
        }
        createdJson.append("]");

        saveMenuFile();
        saveOrdersFile();
        return createdJson.toString();
    }

    public synchronized void updateOrderStatus(String orderId, String nextStatus) {
        for (int i = 0; i < orderCount; i++) {
            if (orders[i].orderId.equalsIgnoreCase(orderId)) {
                orders[i].status = nextStatus;
                saveOrdersFile();
                return;
            }
        }
    }

    // -------------------------------------------------------------------------
    // REVIEWS MANAGEMENT
    // -------------------------------------------------------------------------
    public synchronized Review addReview(String cafe, String matric, int stars, String comment) {
        int clampedStars = Math.max(1, Math.min(5, stars));
        String revId = String.format("REV-%02d", reviewCount + 1);
        String today = LocalDate.now().toString();
        String cleanComment = comment.replace("|", "/").replace("\n", " ").trim();

        Review rev = new Review(revId, cafe.toUpperCase(), matric, clampedStars, cleanComment, today);
        if (reviewCount < reviews.length) {
            for (int k = reviewCount; k > 0; k--) {
                reviews[k] = reviews[k - 1];
            }
            reviews[0] = rev;
            reviewCount++;
            saveReviewsFile();
        }
        return rev;
    }

    // -------------------------------------------------------------------------
    // FILE I/O: SAVE & RELOAD .TXT FILES
    // -------------------------------------------------------------------------
    public synchronized void resetToDefaultSeedData() {
        userCount = 0;
        menuCount = 0;
        orderCount = 0;
        reviewCount = 0;

        users[userCount++] = new UserAccount("STUDENT", "25001263", "Aiman Hakim", "KK7");
        users[userCount++] = new UserAccount("STUDENT", "25000334", "Nurul Izzah", "KK11");
        users[userCount++] = new UserAccount("ADMIN", "admin_kafekk7", "Stall Operator KK7", "KK7");
        users[userCount++] = new UserAccount("ADMIN", "admin_kafekk10", "Stall Operator KK10", "KK10");

        // KK7
        menuItems[menuCount++] = new FoodItem("M101", "KK7", "Nasi Ayam Kunyit Berempah", 6.50, 14, 48, "Medium Spice");
        menuItems[menuCount++] = new FoodItem("M102", "KK7", "Nasi Goreng Kampung Telur Mata", 5.50, 18, 34, "Spicy");
        menuItems[menuCount++] = new BeverageItem("M103", "KK7", "Teh Tarik Kaw Ais", 2.20, 25, 52, "Iced 500ml");
        menuItems[menuCount++] = new ComboMeal("M104", "KK7", "Set Jimat Za'ba (Nasi Ayam + Teh Ais)", 7.80, 10, 19, "Save RM 0.90");
        // KK4
        menuItems[menuCount++] = new FoodItem("M201", "KK4", "Nasi Lemak Ayam Goreng Berempah", 6.00, 15, 41, "Sambal Manis");
        menuItems[menuCount++] = new FoodItem("M202", "KK4", "Mee Goreng Mamak Special", 5.00, 12, 22, "Wok Hei");
        menuItems[menuCount++] = new BeverageItem("M203", "KK4", "Kopi O Ais Kaw", 2.00, 30, 39, "Iced");
        menuItems[menuCount++] = new ComboMeal("M204", "KK4", "Bestari Morning Set (Nasi Lemak + Kopi O)", 7.20, 9, 15, "Save RM 0.80");
        // KK5
        menuItems[menuCount++] = new FoodItem("M301", "KK5", "Ayam Penyet Sambal Gesek", 7.50, 11, 37, "Extra Spicy");
        menuItems[menuCount++] = new FoodItem("M302", "KK5", "Bihun Sup Utara Daging", 5.50, 14, 18, "Non-Spicy");
        menuItems[menuCount++] = new BeverageItem("M303", "KK5", "Sirap Bandung Cincau", 2.50, 20, 26, "Cold");
        menuItems[menuCount++] = new ComboMeal("M304", "KK5", "Dayasari Power Combo (Ayam Penyet + Bandung)", 9.00, 8, 12, "Save RM 1.00");
        // KK10
        menuItems[menuCount++] = new FoodItem("M401", "KK10", "Nasi Buttermilk Chicken Crispy", 7.00, 16, 44, "Creamy Mild");
        menuItems[menuCount++] = new FoodItem("M402", "KK10", "Kuey Teow Goreng Kerang", 5.50, 13, 21, "Medium Spice");
        menuItems[menuCount++] = new BeverageItem("M403", "KK10", "Milo Dinosaur Kaw", 3.20, 22, 35, "Iced Malt");
        menuItems[menuCount++] = new ComboMeal("M404", "KK10", "KK10 Study Fuel (Buttermilk + Milo)", 9.20, 10, 17, "Save RM 1.00");
        // KK11
        menuItems[menuCount++] = new FoodItem("M501", "KK11", "Nasi Bajet Ayam Kicap + Sayur", 4.50, 20, 55, "Student Value");
        menuItems[menuCount++] = new FoodItem("M502", "KK11", "Nasi Ayam Hainan Kukus", 6.00, 15, 33, "Garlic Chili");
        menuItems[menuCount++] = new BeverageItem("M503", "KK11", "Limau Ais Asam Boi", 2.20, 24, 29, "Refreshing");
        menuItems[menuCount++] = new ComboMeal("M504", "KK11", "Ungku Aziz Saver (Nasi Bajet + Limau Ais)", 6.00, 12, 24, "Save RM 0.70");
        // KK12
        menuItems[menuCount++] = new FoodItem("M601", "KK12", "Chicken Chop Blackpepper + Fries", 8.50, 10, 28, "Western Grill");
        menuItems[menuCount++] = new FoodItem("M602", "KK12", "Nasi Goreng Pattaya Ayam", 6.50, 14, 31, "Omelette Wrap");
        menuItems[menuCount++] = new BeverageItem("M603", "KK12", "Green Tea Thai Milk Iced", 3.00, 19, 25, "Iced 500ml");
        menuItems[menuCount++] = new ComboMeal("M604", "KK12", "KK12 Grill Set (Chicken Chop + Green Tea)", 10.50, 7, 11, "Save RM 1.00");

        orders[orderCount++] = new Order("ORD-1001", "25001263", "KK7", "1x Nasi Ayam Kunyit Berempah, 1x Teh Tarik Kaw Ais", 7.83, "READY FOR PICKUP", "Today, 12:05 PM");
        orders[orderCount++] = new Order("ORD-1002", "25000334", "KK7", "1x Set Jimat Za'ba (Nasi Ayam + Teh Ais)", 7.02, "PREPARING", "Today, 12:18 PM");
        orders[orderCount++] = new Order("ORD-1003", "25001263", "KK11", "1x Nasi Bajet Ayam Kicap + Sayur", 4.05, "COMPLETED", "Yesterday, 01:15 PM");

        reviews[reviewCount++] = new Review("REV-01", "KK7", "25001263", 5, "Nasi Ayam Kunyit portion at KK7 is super generous and crispy even during lunch rush!", "2026-12-06");
        reviews[reviewCount++] = new Review("REV-02", "KK7", "25000334", 4, "Teh Tarik Kaw Ais is thick and not overly sweet. Fast pickup counter.", "2026-12-07");
        reviews[reviewCount++] = new Review("REV-03", "KK11", "25000334", 5, "Sedap dan murah! Nasi Bajet RM4.50 fits student daily budget easily.", "2026-12-05");
        reviews[reviewCount++] = new Review("REV-04", "KK10", "25001263", 5, "Buttermilk Chicken Crispy + Milo Dinosaur combo is unbeatable before night study.", "2026-12-04");

        saveUsersFile();
        saveMenuFile();
        saveOrdersFile();
        saveReviewsFile();
    }

    private void loadAllFromFiles() {
        userCount = 0;
        menuCount = 0;
        orderCount = 0;
        reviewCount = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(USERS_FILE))) {
            String line;
            while ((line = br.readLine()) != null && userCount < users.length) {
                String[] p = line.split("\\s*\\|\\s*");
                if (p.length >= 4) {
                    users[userCount++] = new UserAccount(p[0], p[1], p[2], p[3]);
                }
            }
        } catch (IOException ignored) { }

        try (BufferedReader br = new BufferedReader(new FileReader(MENU_FILE))) {
            String line;
            while ((line = br.readLine()) != null && menuCount < menuItems.length) {
                String[] p = line.split("\\s*\\|\\s*");
                if (p.length >= 8) {
                    menuItems[menuCount++] = createSubclassInstance(
                            p[0], p[1], p[2], p[3],
                            Double.parseDouble(p[4]),
                            Integer.parseInt(p[5]),
                            Integer.parseInt(p[6]),
                            p[7]
                    );
                }
            }
        } catch (IOException ignored) { }

        try (BufferedReader br = new BufferedReader(new FileReader(ORDERS_FILE))) {
            String line;
            while ((line = br.readLine()) != null && orderCount < orders.length) {
                String[] p = line.split("\\s*\\|\\s*");
                if (p.length >= 7) {
                    orders[orderCount++] = new Order(p[0], p[1], p[2], p[3], Double.parseDouble(p[4]), p[5], p[6]);
                }
            }
        } catch (IOException ignored) { }

        try (BufferedReader br = new BufferedReader(new FileReader(REVIEWS_FILE))) {
            String line;
            while ((line = br.readLine()) != null && reviewCount < reviews.length) {
                String[] p = line.split("\\s*\\|\\s*");
                if (p.length >= 6) {
                    reviews[reviewCount++] = new Review(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4], p[5]);
                }
            }
        } catch (IOException ignored) { }
    }

    private void saveUsersFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(USERS_FILE))) {
            for (int i = 0; i < userCount; i++) pw.println(users[i].toFileLine());
        } catch (IOException e) {
            System.err.println("Error writing users.txt: " + e.getMessage());
        }
    }

    private void saveMenuFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(MENU_FILE))) {
            for (int i = 0; i < menuCount; i++) pw.println(menuItems[i].toFileLine());
        } catch (IOException e) {
            System.err.println("Error writing menu.txt: " + e.getMessage());
        }
    }

    private void saveOrdersFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(ORDERS_FILE))) {
            for (int i = 0; i < orderCount; i++) pw.println(orders[i].toFileLine());
        } catch (IOException e) {
            System.err.println("Error writing orders.txt: " + e.getMessage());
        }
    }

    private void saveReviewsFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(REVIEWS_FILE))) {
            for (int i = 0; i < reviewCount; i++) pw.println(reviews[i].toFileLine());
        } catch (IOException e) {
            System.err.println("Error writing reviews.txt: " + e.getMessage());
        }
    }

    public synchronized String buildFullStateJson() {
        StringBuilder sb = new StringBuilder("{");

        sb.append("\"users\":[");
        for (int i = 0; i < userCount; i++) {
            if (i > 0) sb.append(",");
            sb.append(users[i].toJson());
        }
        sb.append("],");

        sb.append("\"menu\":[");
        for (int i = 0; i < menuCount; i++) {
            if (i > 0) sb.append(",");
            sb.append(menuItems[i].toJson());
        }
        sb.append("],");

        sb.append("\"orders\":[");
        for (int i = 0; i < orderCount; i++) {
            if (i > 0) sb.append(",");
            sb.append(orders[i].toJson());
        }
        sb.append("],");

        sb.append("\"reviews\":[");
        for (int i = 0; i < reviewCount; i++) {
            if (i > 0) sb.append(",");
            sb.append(reviews[i].toJson());
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }
}
