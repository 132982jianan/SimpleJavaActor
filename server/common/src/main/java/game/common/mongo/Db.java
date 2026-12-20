package game.common.mongo;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;
import game.common.db.DbAccount;
import game.common.db.DbGlobal;
import game.common.db.DbGomokuReplay;
import game.common.db.DbPlayer;

/*
 功能：全局 MongoDB 业务集合统一注册入口（精简为五子棋底座：Global / Account / Player / GomokuReplay）。
 */
public final class Db {
    public static volatile DbCollection<Integer, DbGlobal> dbGlobal;
    public static volatile DbCollection<String, DbAccount> dbAccount;
    public static volatile DbCollection<Long, DbPlayer> dbPlayer;
    public static volatile DbCollection<Long, DbGomokuReplay> dbGomokuReplay;

    private Db() {
    }

    public static void start() {
        start(Mongo.getDatabase());
    }

    public static void start(MongoDatabase database) {
        dbGlobal = DbCollection.create(database, DbGlobal.class);
        dbAccount = DbCollection.create(database, DbAccount.class);
        dbPlayer = DbCollection.create(database, DbPlayer.class);
        dbGomokuReplay = DbCollection.create(database, DbGomokuReplay.class);

        dbGomokuReplay.createIndex("endedAt");
        dbGomokuReplay.createIndex(Indexes.compoundIndex(
                Indexes.ascending("players.playerId"),
                Indexes.descending("endedAt", "_id")
        ));

        dbPlayer.createIndex("accountId");
        dbPlayer.createIndex("nickname");
        dbPlayer.createIndex("score");
    }
}
