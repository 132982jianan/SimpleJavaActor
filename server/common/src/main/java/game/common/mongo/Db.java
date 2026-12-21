package game.common.mongo;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;
import game.common.db.DbAccount;
import game.common.db.DbGlobal;
import game.common.db.DbRole;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;

/*
 功能：MongoDB 业务集合统一注册入口（全局库保存 DbAccount 与全局发号器，1~10服 game 节点按 mmo_sN 独立分库保存本服角色与本服发号器）。
 */
public final class Db {
    // 所属当前节点的主发号器集合（gameN 指向 mmo_sN，其余节点指向 mmo_global）
    public static volatile DbCollection<Integer, DbGlobal> dbGlobal;
    // 跨服全局发号器集合（始终指向 mmo_global，用于 Team / CrossMap 全局序号）
    public static volatile DbCollection<Integer, DbGlobal> dbClusterGlobal;
    // 全局账号集合（始终指向 mmo_global，保证跨服原子占位与顶号互踢）
    public static volatile DbCollection<String, DbAccount> dbAccount;
    // 本服传奇角色集合（gameN 指向 mmo_sN，彻底实现 1~10 服数据物理分库隔离）
    public static volatile DbCollection<Long, DbRole> dbRole;

    private Db() {
    }

    public static void start(NodeKind kind, NodeId nodeId) {
        MongoDatabase globalDb = Mongo.getGlobalDatabase();
        MongoDatabase sectorDb = (kind == NodeKind.game)
                ? Mongo.getSectorDatabase(nodeId.id())
                : globalDb;
        start(globalDb, sectorDb);
    }

    public static void start() {
        MongoDatabase globalDb = Mongo.getGlobalDatabase();
        start(globalDb, globalDb);
    }

    public static void start(MongoDatabase globalDatabase, MongoDatabase sectorDatabase) {
        dbClusterGlobal = DbCollection.create(globalDatabase, DbGlobal.class);
        dbAccount = DbCollection.create(globalDatabase, DbAccount.class);
        dbGlobal = DbCollection.create(sectorDatabase, DbGlobal.class);
        dbRole = DbCollection.create(sectorDatabase, DbRole.class);

        dbRole.createIndex("accountId");
        dbRole.createIndex(Indexes.compoundIndex(
                Indexes.ascending("accountId"),
                Indexes.ascending("deleted")
        ));
        dbRole.createIndex("nickname");
        dbRole.createIndex("power");
    }
}
