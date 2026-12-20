package game.common.modules.id;

import game.common.context.NodeContext;
import game.common.db.DbGlobal;
import game.common.db.SeqType;
import game.common.modules.id.model.IdGroup;
import game.common.modules.id.model.PlayerId;
import game.common.mongo.Db;
import game.common.mongo.GlobalDb;
import game.common.nacos.NodeInfo;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import java.util.concurrent.locks.ReentrantLock;

/*
 功能：全局业务发号服务（玩家 ID / 五子棋房间 ID / 棋谱 ID 走 MongoDB 原子序号；聊天 ID 走节点内 IdGroup）。
 */
public final class IdService implements IService {
    private final ReentrantLock chatIdLock = new ReentrantLock();
    private volatile IdGroup chatIdGroup;

    public static IdService getIns() {
        return SingletonFactory.getInst(IdService.class);
    }

    private IdGroup ensureChatIdGroup() {
        IdGroup existing = this.chatIdGroup;
        if (existing != null) {
            return existing;
        }
        chatIdLock.lock();
        try {
            existing = this.chatIdGroup;
            if (existing == null) {
                int group = 0;
                if (NodeContext.isNodeInfoInitialized()) {
                    NodeInfo selfNode = NodeContext.getSelfNodeInfo();
                    int nodeNum = selfNode.nodeId().id();
                    if (nodeNum < 1 || nodeNum > 127) {
                        throw new IllegalArgumentException("节点编号超出聊天发号器支持范围(1..127): " + nodeNum);
                    }
                    group = (selfNode.kind().ordinal() << 7) | nodeNum;
                }
                existing = new IdGroup(group);
                this.chatIdGroup = existing;
            }
            return existing;
        } finally {
            chatIdLock.unlock();
        }
    }

    /*
     功能：从本节点的发号器生成房间聊天消息 ID。
     */
    public long newChatId() {
        return ensureChatIdGroup().genId();
    }

    /*
     功能：分配数据库序列并按区码生成全局唯一玩家 ID。
     */
    public PlayerId newPlayerId() {
        long seq = Db.dbGlobal.inc(DbGlobal.ID, "seq", SeqType.Player.name(), 1L);
        return PlayerId.genPlayerId(seq, GlobalDb.getCode());
    }

    /*
     功能：原子递增五子棋房间序列，返回新五子棋房间 ID。
     */
    public long newGomokuRoomId() {
        return Db.dbGlobal.inc(DbGlobal.ID, "seq", SeqType.GomokuRoom.name(), 1L);
    }

    /*
     功能：原子递增五子棋终局棋谱独立序号（删除过期棋谱不回收编号）。
     */
    public long newGomokuReplayId() {
        return Db.dbGlobal.inc(DbGlobal.ID, "seq", SeqType.GomokuReplay.name(), 1L);
    }
}
