package game.common.http;

/*
 功能：无请求体或无响应体时的占位类型（对应 GET 请求体声明）。
 */
public final class HttpEmpty {
    public static final HttpEmpty INSTANCE = new HttpEmpty();

    private HttpEmpty() {
    }
}
