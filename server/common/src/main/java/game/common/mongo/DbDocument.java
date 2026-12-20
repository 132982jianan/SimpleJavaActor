package game.common.mongo;

/*
 功能：MongoDB 持久化文档统一接口约定（保留 DbDocument 命名）。
 */
public interface DbDocument<Id> {
    Id getId();
}
