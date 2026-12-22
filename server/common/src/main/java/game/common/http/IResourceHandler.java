package game.common.http;

import game.common.service.IService;

/*
 功能：类型化 HTTP 资源接口契约，所有 Portal / Insight Controller 均实现此接口。
 */
public interface IResourceHandler<Path, Req, Rep> extends IService {
    Rep handlerCall(HttpCallContext httpCallContext, Path path, Req request);
}
