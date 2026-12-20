package game.common.http;

import com.sun.net.httpserver.HttpExchange;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/*
 功能：单次 HTTP 调用上下文封装。
 */
public final class HttpCallContext {
    private final HttpExchange exchange;
    private final Map<String, List<String>> queryParamName2ValuesMap;
    private int statusCode = 200;

    public HttpCallContext(HttpExchange exchange, Map<String, List<String>> queryParamName2ValuesMap) {
        this.exchange = exchange;
        this.queryParamName2ValuesMap = Collections.unmodifiableMap(queryParamName2ValuesMap);
    }

    public HttpExchange getExchange() {
        return exchange;
    }

    public String getRequestPath() {
        return exchange.getRequestURI().getPath();
    }

    public Map<String, List<String>> getQueryParams() {
        return queryParamName2ValuesMap;
    }

    public String getQueryParam(String name) {
        List<String> values = queryParamName2ValuesMap.get(name);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.getFirst();
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }
}
