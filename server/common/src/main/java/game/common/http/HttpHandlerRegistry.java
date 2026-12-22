package game.common.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import game.common.log.CallOrigin;
import game.common.log.CallOriginSnapshot;
import game.common.log.MsgLog;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 功能：类型化 HTTP 路由注册与分发核心，提供启动期重复路由/GET请求体校验、自动 CORS/OPTIONS、CallOrigin 注入与结构化日志。
 */
public final class HttpHandlerRegistry {
    public static final ObjectMapper HTTP_JSON = createObjectMapper();

    private static final Pattern PATH_VAR_PATTERN = Pattern.compile("\\{([^/]+)}");

    private HttpHandlerRegistry() {
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        return mapper;
    }

    private record RouteBinding(
            HttpVerb method,
            String pathTemplate,
            Pattern pathRegex,
            List<String> pathVarNames,
            Class<?> pathClass,
            JavaType requestType,
            boolean emptyRequest,
            JavaType responseType,
            IResourceHandler<Object, Object, Object> controller
    ) {
    }

    private record RouteKey(HttpVerb method, String pathTemplate) {
    }

    public static void install(HttpServer server, List<? extends IResourceHandler<?, ?, ?>> controllers) {
        List<RouteBinding> bindings = compileBindings(controllers);
        Map<String, List<RouteBinding>> path2RoutesMap = new LinkedHashMap<>();
        for (RouteBinding binding : bindings) {
            path2RoutesMap.computeIfAbsent(binding.pathTemplate(), ignored -> new ArrayList<>()).add(binding);
        }

        // 按静态路径优先、再按路径段数降序排序，保证精确路由优先匹配
        List<Map.Entry<String, List<RouteBinding>>> routeGroups = new ArrayList<>(path2RoutesMap.entrySet());
        routeGroups.sort(Comparator
                .comparingInt((Map.Entry<String, List<RouteBinding>> entry) -> entry.getValue().getFirst().pathVarNames().size())
                .thenComparing(entry -> -entry.getKey().length()));

        server.createContext("/", exchange -> handleExchange(exchange, routeGroups));
    }

    @SuppressWarnings("unchecked")
    private static List<RouteBinding> compileBindings(List<? extends IResourceHandler<?, ?, ?>> controllers) {
        List<RouteBinding> bindings = new ArrayList<>(controllers.size());
        Set<RouteKey> uniqueKeys = new HashSet<>();

        for (IResourceHandler<?, ?, ?> controller : controllers) {
            Class<?> controllerClass = controller.getClass();
            HttpEndpoint endpoint = controllerClass.getAnnotation(HttpEndpoint.class);
            if (endpoint == null) {
                throw new IllegalArgumentException("Controller 缺少 @HttpEndpoint：" + controllerClass.getName());
            }

            ParameterizedType contractType = resolveResourceHandlerType(controllerClass);
            if (contractType == null) {
                throw new IllegalArgumentException("无法解析 IResourceHandler 泛型参数：" + controllerClass.getName());
            }
            Type[] typeArguments = contractType.getActualTypeArguments();
            Class<?> pathClass = rawClassOf(typeArguments[0]);
            JavaType requestType = HTTP_JSON.constructType(typeArguments[1]);
            JavaType responseType = HTTP_JSON.constructType(typeArguments[2]);

            boolean emptyRequest = isEmptyType(requestType.getRawClass());
            if (endpoint.value() == HttpVerb.GET && !emptyRequest) {
                throw new IllegalArgumentException("GET Controller 不能声明请求体：" + controllerClass.getName());
            }

            HttpPath httpPath = pathClass.getAnnotation(HttpPath.class);
            if (httpPath == null || httpPath.value().isBlank()) {
                throw new IllegalArgumentException("Path 类缺少 @HttpPath 注解：" + pathClass.getName());
            }
            String pathTemplate = normalizePath(httpPath.value());
            RouteKey key = new RouteKey(endpoint.value(), pathTemplate);
            if (!uniqueKeys.add(key)) {
                throw new IllegalArgumentException("HTTP 路由重复：" + endpoint.value() + " " + pathTemplate);
            }

            List<String> pathVariableNames = new ArrayList<>();
            Pattern regex = compilePathPattern(pathTemplate, pathVariableNames);
            bindings.add(new RouteBinding(
                    endpoint.value(),
                    pathTemplate,
                    regex,
                    pathVariableNames,
                    pathClass,
                    requestType,
                    emptyRequest,
                    responseType,
                    (IResourceHandler<Object, Object, Object>) controller
            ));
        }
        return bindings;
    }

    private static void handleExchange(
            HttpExchange exchange,
            List<Map.Entry<String, List<RouteBinding>>> routeGroups
    ) {
        String requestPath = normalizePath(exchange.getRequestURI().getPath());
        String rawMethod = exchange.getRequestMethod().toUpperCase();

        try {
            List<RouteBinding> matchedGroup = null;
            Map<String, String> pathVar2ValueMap = Map.of();
            for (Map.Entry<String, List<RouteBinding>> groupEntry : routeGroups) {
                RouteBinding sample = groupEntry.getValue().getFirst();
                Matcher matcher = sample.pathRegex().matcher(requestPath);
                if (matcher.matches()) {
                    matchedGroup = groupEntry.getValue();
                    if (!sample.pathVarNames().isEmpty()) {
                        Map<String, String> extracted = new LinkedHashMap<>();
                        for (int i = 0; i < sample.pathVarNames().size(); i++) {
                            extracted.put(
                                    sample.pathVarNames().get(i),
                                    URLDecoder.decode(matcher.group(i + 1), StandardCharsets.UTF_8)
                            );
                        }
                        pathVar2ValueMap = extracted;
                    }
                    break;
                }
            }

            if (matchedGroup == null) {
                addCorsHeaders(exchange, "GET, POST, PUT, DELETE, PATCH, OPTIONS");
                sendBytes(exchange, 404, "{\"error\":\"Not Found\"}".getBytes(StandardCharsets.UTF_8));
                return;
            }

            Set<String> allowedMethods = new LinkedHashSet<>();
            for (RouteBinding route : matchedGroup) {
                allowedMethods.add(route.method().name());
            }
            allowedMethods.add("OPTIONS");
            String allowMethodsHeader = String.join(", ", allowedMethods);

            if ("OPTIONS".equals(rawMethod)) {
                addCorsHeaders(exchange, allowMethodsHeader);
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            RouteBinding matchedBinding = null;
            for (RouteBinding route : matchedGroup) {
                if (route.method().name().equals(rawMethod)) {
                    matchedBinding = route;
                    break;
                }
            }
            if (matchedBinding == null) {
                addCorsHeaders(exchange, allowMethodsHeader);
                sendBytes(exchange, 405, "{\"error\":\"Method Not Allowed\"}".getBytes(StandardCharsets.UTF_8));
                return;
            }

            dispatchBinding(exchange, matchedBinding, requestPath, pathVar2ValueMap, allowMethodsHeader);
        } catch (Throwable throwable) {
            try {
                sendBytes(exchange, 500, "{\"error\":\"Internal Server Error\"}".getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                exchange.close();
            }
        }
    }

    private static void dispatchBinding(
            HttpExchange exchange,
            RouteBinding binding,
            String requestPath,
            Map<String, String> pathVar2ValueMap,
            String allowMethodsHeader
    ) throws IOException {
        addCorsHeaders(exchange, allowMethodsHeader);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");

        long startNanos = System.nanoTime();
        Map<String, List<String>> queryParamName2ValuesMap = parseQueryParams(exchange.getRequestURI().getRawQuery());
        HttpCallContext callContext = new HttpCallContext(exchange, queryParamName2ValuesMap);

        Object pathObject = null;
        Object requestBody = HttpEmpty.INSTANCE;
        try {
            pathObject = instantiatePathObject(binding.pathClass(), pathVar2ValueMap, queryParamName2ValuesMap);
            if (!binding.emptyRequest()) {
                requestBody = readRequestBody(exchange, binding.requestType());
            }

            final Object finalPath = pathObject;
            final Object finalBody = requestBody;
            String controllerOrigin = CallOrigin.formatComponent(binding.controller().getClass().getSimpleName());
            Object responseBody = CallOrigin.withSnapshot(
                    new CallOriginSnapshot(controllerOrigin),
                    () -> binding.controller().handlerCall(callContext, finalPath, finalBody)
            );

            byte[] responseBytes;
            String responseText;
            if (responseBody == null || responseBody instanceof HttpEmpty) {
                responseText = "{}";
                responseBytes = responseText.getBytes(StandardCharsets.UTF_8);
            } else {
                responseText = HTTP_JSON.writeValueAsString(responseBody);
                responseBytes = responseText.getBytes(StandardCharsets.UTF_8);
            }

            int statusCode = callContext.getStatusCode();
            // 先完成响应序列化与网络写回，再打印 [HTTP] 成功日志，杜绝虚假 200 日志
            sendBytes(exchange, statusCode, responseBytes);

            long costMillis = (System.nanoTime() - startNanos) / 1_000_000L;
            if (MsgLog.isHttpInfoEnabled()) {
                String requestParameters = formatRequestParams(
                        binding,
                        pathVar2ValueMap,
                        queryParamName2ValuesMap,
                        requestBody
                );
                MsgLog.logHttp(
                        binding.method().name(),
                        requestPath,
                        statusCode,
                        costMillis,
                        requestParameters,
                        responseText
                );
            }
        } catch (Throwable throwable) {
            long costMillis = (System.nanoTime() - startNanos) / 1_000_000L;
            int errorStatusCode = resolveErrorStatusCode(throwable);
            String requestParameters = formatRequestParams(
                    binding,
                    pathVar2ValueMap,
                    queryParamName2ValuesMap,
                    requestBody
            );
            MsgLog.logHttpError(
                    binding.method().name(),
                    requestPath,
                    errorStatusCode,
                    costMillis,
                    requestParameters,
                    throwable
            );

            String errorPayload = buildErrorJson(throwable);
            sendBytes(exchange, errorStatusCode, errorPayload.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static Object readRequestBody(HttpExchange exchange, JavaType requestType) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType != null && !contentType.isBlank() && !contentType.toLowerCase().contains("application/json")) {
            throw new HttpStatusException(415, "Unsupported Content-Type: " + contentType);
        }
        byte[] rawBytes;
        try (InputStream inputStream = exchange.getRequestBody()) {
            rawBytes = inputStream.readAllBytes();
        }
        if (rawBytes.length == 0) {
            throw new HttpStatusException(400, "请求体不能为空");
        }
        try {
            return HTTP_JSON.readValue(rawBytes, requestType);
        } catch (JsonProcessingException jsonProcessingException) {
            throw new HttpStatusException(
                    400,
                    "请求体 JSON 解析失败: " + jsonProcessingException.getOriginalMessage(),
                    jsonProcessingException
            );
        }
    }

    private static Object instantiatePathObject(
            Class<?> pathClass,
            Map<String, String> pathVar2ValueMap,
            Map<String, List<String>> queryParamName2ValuesMap
    ) {
        try {
            if (pathClass.isRecord()) {
                RecordComponent[] components = pathClass.getRecordComponents();
                Class<?>[] parameterTypes = new Class<?>[components.length];
                Object[] arguments = new Object[components.length];
                for (int i = 0; i < components.length; i++) {
                    RecordComponent component = components[i];
                    parameterTypes[i] = component.getType();
                    String name = component.getName();
                    String rawValue = pathVar2ValueMap.get(name);
                    if (rawValue == null) {
                        List<String> queryValues = queryParamName2ValuesMap.get(name);
                        if (queryValues != null && !queryValues.isEmpty()) {
                            rawValue = queryValues.getFirst();
                        }
                    }
                    arguments[i] = convertScalar(rawValue, component.getType(), name);
                }
                Constructor<?> constructor = pathClass.getDeclaredConstructor(parameterTypes);
                constructor.setAccessible(true);
                return constructor.newInstance(arguments);
            }

            if (pathVar2ValueMap.isEmpty() && queryParamName2ValuesMap.isEmpty()) {
                Constructor<?> constructor = pathClass.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            }

            Map<String, Object> combined = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> entry : queryParamName2ValuesMap.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    combined.put(entry.getKey(), entry.getValue().getFirst());
                }
            }
            combined.putAll(pathVar2ValueMap);
            return HTTP_JSON.convertValue(combined, pathClass);
        } catch (HttpStatusException httpStatusException) {
            throw httpStatusException;
        } catch (Exception exception) {
            throw new HttpStatusException(400, "路径或查询参数解析失败: " + exception.getMessage(), exception);
        }
    }

    private static Object convertScalar(String rawValue, Class<?> targetType, String parameterName) {
        if (rawValue == null) {
            if (targetType.isPrimitive()) {
                throw new HttpStatusException(400, "缺少必填参数: " + parameterName);
            }
            return null;
        }
        if (targetType == String.class) {
            return rawValue;
        }
        try {
            if (targetType == int.class || targetType == Integer.class) {
                return Integer.parseInt(rawValue);
            }
            if (targetType == long.class || targetType == Long.class) {
                return Long.parseLong(rawValue);
            }
            if (targetType == boolean.class || targetType == Boolean.class) {
                return Boolean.parseBoolean(rawValue);
            }
            if (targetType == double.class || targetType == Double.class) {
                return Double.parseDouble(rawValue);
            }
            return HTTP_JSON.convertValue(rawValue, targetType);
        } catch (Exception exception) {
            throw new HttpStatusException(400, "参数类型不合法: " + parameterName + "=" + rawValue, exception);
        }
    }

    private static String formatRequestParams(
            RouteBinding binding,
            Map<String, String> pathVar2ValueMap,
            Map<String, List<String>> queryParamName2ValuesMap,
            Object requestBody
    ) {
        Map<String, Object> sectionName2ValueMap = new LinkedHashMap<>();
        if (!pathVar2ValueMap.isEmpty()) {
            Map<String, Object> typedPathMap = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : pathVar2ValueMap.entrySet()) {
                typedPathMap.put(entry.getKey(), parseLogScalar(entry.getValue()));
            }
            sectionName2ValueMap.put("path", typedPathMap);
        }
        if (!queryParamName2ValuesMap.isEmpty()) {
            Map<String, Object> queryMap = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> entry : queryParamName2ValuesMap.entrySet()) {
                List<String> values = entry.getValue();
                if (values.size() <= 1) {
                    queryMap.put(entry.getKey(), values.isEmpty() ? "" : values.getFirst());
                } else {
                    queryMap.put(entry.getKey(), values);
                }
            }
            sectionName2ValueMap.put("query", queryMap);
        }
        if (!binding.emptyRequest() && requestBody != null && !(requestBody instanceof HttpEmpty)) {
            sectionName2ValueMap.put("body", requestBody);
        }
        try {
            return HTTP_JSON.writeValueAsString(sectionName2ValueMap);
        } catch (JsonProcessingException jsonProcessingException) {
            return "{}";
        }
    }

    private static Object parseLogScalar(String rawValue) {
        try {
            return Long.parseLong(rawValue);
        } catch (NumberFormatException ignored) {
            return rawValue;
        }
    }

    private static Map<String, List<String>> parseQueryParams(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return Map.of();
        }
        Map<String, List<String>> queryMap = new LinkedHashMap<>();
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            if (pair.isEmpty()) {
                continue;
            }
            int equalsIndex = pair.indexOf('=');
            String rawKey = equalsIndex >= 0 ? pair.substring(0, equalsIndex) : pair;
            String rawValue = equalsIndex >= 0 ? pair.substring(equalsIndex + 1) : "";
            String key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8);
            String value = URLDecoder.decode(rawValue, StandardCharsets.UTF_8);
            queryMap.computeIfAbsent(key, ignored -> new ArrayList<>()).add(value);
        }
        return queryMap;
    }

    private static Pattern compilePathPattern(String pathTemplate, List<String> variableNamesOut) {
        Matcher matcher = PATH_VAR_PATTERN.matcher(pathTemplate);
        StringBuilder regexBuilder = new StringBuilder("^");
        int lastIndex = 0;
        while (matcher.find()) {
            regexBuilder.append(Pattern.quote(pathTemplate.substring(lastIndex, matcher.start())));
            variableNamesOut.add(matcher.group(1));
            regexBuilder.append("([^/]+)");
            lastIndex = matcher.end();
        }
        regexBuilder.append(Pattern.quote(pathTemplate.substring(lastIndex)));
        regexBuilder.append("$");
        return Pattern.compile(regexBuilder.toString());
    }

    private static String normalizePath(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return "/";
        }
        String trimmed = rawPath.trim();
        if (!trimmed.startsWith("/")) {
            trimmed = "/" + trimmed;
        }
        if (trimmed.length() > 1 && trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static ParameterizedType resolveResourceHandlerType(Class<?> targetClass) {
        Class<?> current = targetClass;
        while (current != null && current != Object.class) {
            for (Type genericInterface : current.getGenericInterfaces()) {
                if (genericInterface instanceof ParameterizedType parameterized
                        && parameterized.getRawType() == IResourceHandler.class) {
                    return parameterized;
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }

    private static Class<?> rawClassOf(Type type) {
        if (type instanceof Class<?> rawClass) {
            return rawClass;
        }
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() instanceof Class<?> rawClass) {
            return rawClass;
        }
        throw new IllegalArgumentException("不支持的类型声明: " + type);
    }

    private static boolean isEmptyType(Class<?> rawClass) {
        return rawClass == HttpEmpty.class || rawClass == Void.class || rawClass == void.class;
    }

    private static int resolveErrorStatusCode(Throwable throwable) {
        if (throwable instanceof HttpStatusException httpStatusException) {
            return httpStatusException.getStatusCode();
        }
        if (throwable instanceof IllegalArgumentException) {
            return 400;
        }
        return 500;
    }

    private static String buildErrorJson(Throwable throwable) {
        String message = throwable.getMessage() != null
                ? throwable.getMessage()
                : throwable.getClass().getSimpleName();
        try {
            return HTTP_JSON.writeValueAsString(Map.of("error", message));
        } catch (JsonProcessingException ignored) {
            return "{\"error\":\"Internal Server Error\"}";
        }
    }

    private static void addCorsHeaders(HttpExchange exchange, String methods) {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", methods);
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static void sendBytes(HttpExchange exchange, int statusCode, byte[] bodyBytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bodyBytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bodyBytes);
        }
    }
}
