package game.center.modules.gomokumatch.manager;

import game.center.modules.gomokumatch.actor.GomokuMatchActor;
import game.center.modules.gomokumatch.actor.GomokuMatchActorId;
import game.center.modules.gomokumatch.actor.GomokuMatchActorState;
import game.center.modules.gomokumatch.model.GomokuMatchEntry;
import game.center.modules.gomokuroommgr.GomokuRoomRouteService;
import game.common.actor.ActorManagerService;
import game.common.modules.id.IdService;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.proto.ErrorCode;
import game.proto.GomokuPieceColor;
import game.proto.GomokuRoomSnapshotPush;
import game.rpc.proto.CenterCancelGomokuMatchAnswer;
import game.rpc.proto.CenterCancelGomokuMatchAsk;
import game.rpc.proto.CenterJoinGomokuMatchAnswer;
import game.rpc.proto.CenterJoinGomokuMatchAsk;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GomokuRoomCreateAnswer;
import game.rpc.proto.GomokuRoomCreateAsk;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAnswer;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAsk;
import game.rpc.proto.GomokuRoomMgrRegisterAsk;
import game.rpc.proto.GomokuRoomPlayerInit;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：GomokuMatchActor 生命周期与 100% Protobuf 五子棋全局 FIFO 匹配管理器。
 */
public final class GomokuMatchActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GomokuMatchActorManager.class);

    // 向 GomokuMatchActor 邮箱执行入队与取消匹配的同步调用
    private ActorManagerService actorManagerService;
    // 配对成功开房时生成全局唯一的五子棋房间 ID
    private IdService idService;
    // 入队前校验玩家是否已在房间，开房后向 GomokuRoomMgrActor 登记房间路由
    private GomokuRoomRouteService gomokuRoomRouteService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        idService = IdService.getIns();
        gomokuRoomRouteService = GomokuRoomRouteService.getIns();
    }

    private GomokuMatchActorState ensureState(GomokuMatchActor actor) {
        if (!actor.hasState()) {
            actor.setState(new GomokuMatchActorState());
        }
        return actor.getState();
    }

    /*
     功能：将玩家加入五子棋全局 FIFO 匹配队列并尝试配对开房。
     */
    public CenterJoinGomokuMatchAnswer handleGomokuMatchJoinQueue(
            GomokuMatchActor actor,
            CenterJoinGomokuMatchAsk request
    ) {
        GomokuMatchActorState state = ensureState(actor);
        long playerId = request.getBrief().getPlayerId();

        GomokuRoomMgrQueryPlayerAnswer gomokuRoomQuery = gomokuRoomRouteService
                .callGomokuRoomMgrActorQueryPlayerRoom(
                        GomokuRoomMgrQueryPlayerAsk.newBuilder().setPlayerId(playerId).build()
                );
        if (gomokuRoomQuery.getInRoom()) {
            return CenterJoinGomokuMatchAnswer.newBuilder()
                    .setCode(ErrorCode.MatchAlreadyInRoom)
                    .setQueueSize(state.getPlayerId2MatchEntryMap().size())
                    .build();
        }
        if (state.getPlayerId2MatchEntryMap().containsKey(playerId)) {
            return CenterJoinGomokuMatchAnswer.newBuilder()
                    .setCode(ErrorCode.MatchAlreadyInQueue)
                    .setQueueSize(state.getPlayerId2MatchEntryMap().size())
                    .build();
        }

        state.getPlayerId2MatchEntryMap().put(
                playerId,
                new GomokuMatchEntry(request.getBrief(), new NodeId(request.getGameNodeId()), GameClock.nowMillis())
        );
        logger.info("玩家进入五子棋匹配队列: playerId={}, queueSize={}",
                playerId, state.getPlayerId2MatchEntryMap().size());

        if (state.getPlayerId2MatchEntryMap().size() >= 2) {
            tryPairTopTwo(state);
        }
        return CenterJoinGomokuMatchAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setQueueSize(state.getPlayerId2MatchEntryMap().size())
                .build();
    }

    /*
     功能：将玩家移出五子棋匹配队列，返回实际移除结果（removed == true 时 Game 才全额退豆）。
     */
    public CenterCancelGomokuMatchAnswer handleGomokuMatchCancelQueue(
            GomokuMatchActor actor,
            CenterCancelGomokuMatchAsk request
    ) {
        GomokuMatchActorState state = ensureState(actor);
        boolean removedFromQueue = state.getPlayerId2MatchEntryMap().remove(request.getPlayerId()) != null;
        return CenterCancelGomokuMatchAnswer.newBuilder()
                .setCode(removedFromQueue ? ErrorCode.ErrOk : ErrorCode.MatchNotInQueue)
                .setRemoved(removedFromQueue)
                .build();
    }

    /*
     功能：投递玩家加入五子棋匹配队列请求至 GomokuMatchActor。
     */
    public CenterJoinGomokuMatchAnswer callGomokuMatchActorJoinMatch(CenterJoinGomokuMatchAsk request) {
        CenterJoinGomokuMatchAnswer answer = actorManagerService.callProto(GomokuMatchActorId.INSTANCE, request);
        return answer != null
                ? answer
                : CenterJoinGomokuMatchAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    /*
     功能：投递玩家取消五子棋匹配请求至 GomokuMatchActor。
     */
    public CenterCancelGomokuMatchAnswer callGomokuMatchActorCancelMatch(CenterCancelGomokuMatchAsk request) {
        CenterCancelGomokuMatchAnswer answer = actorManagerService.callProto(GomokuMatchActorId.INSTANCE, request);
        return answer != null
                ? answer
                : CenterCancelGomokuMatchAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).setRemoved(false).build();
    }

    private void tryPairTopTwo(GomokuMatchActorState state) {
        NodeInfo roomNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.room);
        if (roomNode == null) {
            logger.warn("当前无可用 Room 节点，暂缓五子棋配对");
            return;
        }

        Iterator<Map.Entry<Long, GomokuMatchEntry>> iterator = state.getPlayerId2MatchEntryMap().entrySet().iterator();
        GomokuMatchEntry firstMatchEntry = iterator.next().getValue();
        iterator.remove();
        GomokuMatchEntry secondMatchEntry = iterator.next().getValue();
        iterator.remove();

        boolean firstIsBlack = ThreadLocalRandom.current().nextBoolean();
        GomokuMatchEntry blackMatchEntry = firstIsBlack ? firstMatchEntry : secondMatchEntry;
        GomokuMatchEntry whiteMatchEntry = firstIsBlack ? secondMatchEntry : firstMatchEntry;
        long roomId = idService.newGomokuRoomId();

        GomokuRoomCreateAnswer createResp = Cluster.callGomokuRoom(roomNode.nodeId(), stub -> stub.createGomokuRoom(
                GomokuRoomCreateAsk.newBuilder()
                        .setRoomId(roomId)
                        .addPlayers(GomokuRoomPlayerInit.newBuilder()
                                .setBrief(blackMatchEntry.brief())
                                .setGameNodeId(blackMatchEntry.gameNodeId().id())
                                .setColor(GomokuPieceColor.GomokuPieceBlack.getNumber())
                                .build())
                        .addPlayers(GomokuRoomPlayerInit.newBuilder()
                                .setBrief(whiteMatchEntry.brief())
                                .setGameNodeId(whiteMatchEntry.gameNodeId().id())
                                .setColor(GomokuPieceColor.GomokuPieceWhite.getNumber())
                                .build())
                        .build()
        ));

        if (createResp == null || !createResp.getOk()) {
            logger.error("Room.CreateGomokuRoom 失败，放回匹配队列: roomId={}, msg={}",
                    roomId, createResp != null ? createResp.getMessage() : "null");
            state.getPlayerId2MatchEntryMap().put(firstMatchEntry.brief().getPlayerId(), firstMatchEntry);
            state.getPlayerId2MatchEntryMap().put(secondMatchEntry.brief().getPlayerId(), secondMatchEntry);
            return;
        }

        gomokuRoomRouteService.callGomokuRoomMgrActorRegisterRoom(
                GomokuRoomMgrRegisterAsk.newBuilder()
                        .setRoomId(roomId)
                        .setRoomNodeId(roomNode.nodeId().id())
                        .addPlayerIds(blackMatchEntry.brief().getPlayerId())
                        .addPlayerIds(whiteMatchEntry.brief().getPlayerId())
                        .build()
        );

        GomokuRoomSnapshotPush initialSnapshot = createResp.hasInitialSnapshot()
                ? createResp.getInitialSnapshot()
                : null;
        postGameGomokuMatchSuccess(
                blackMatchEntry,
                whiteMatchEntry,
                roomId,
                roomNode.nodeId().id(),
                GomokuPieceColor.GomokuPieceBlack.getNumber(),
                initialSnapshot
        );
        postGameGomokuMatchSuccess(
                whiteMatchEntry,
                blackMatchEntry,
                roomId,
                roomNode.nodeId().id(),
                GomokuPieceColor.GomokuPieceWhite.getNumber(),
                initialSnapshot
        );
        logger.info(
                "五子棋匹配成功并建房: roomId={}, roomNode={}, black={}, white={}",
                roomId,
                roomNode.processName(),
                blackMatchEntry.brief().getPlayerId(),
                whiteMatchEntry.brief().getPlayerId()
        );
    }

    private void postGameGomokuMatchSuccess(
            GomokuMatchEntry self,
            GomokuMatchEntry opponent,
            long roomId,
            int roomNodeId,
            int myColor,
            GomokuRoomSnapshotPush initialSnapshot
    ) {
        GameGomokuMatchSuccessAsk.Builder builder = GameGomokuMatchSuccessAsk.newBuilder()
                .setPlayerId(self.brief().getPlayerId())
                .setRoomId(roomId)
                .setRoomNodeId(roomNodeId)
                .setOpponentId(opponent.brief().getPlayerId())
                .setOpponentName(opponent.brief().getNickname())
                .setMyColor(myColor);
        if (initialSnapshot != null) {
            builder.setInitialSnapshot(initialSnapshot);
        }
        GameGomokuMatchSuccessAsk ask = builder.build();
        Cluster.postGame(self.gameNodeId(), stub -> stub.notifyGomokuMatchSuccess(ask));
    }
}
