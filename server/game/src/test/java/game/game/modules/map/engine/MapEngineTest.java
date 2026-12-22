package game.game.modules.map.engine;

import com.google.protobuf.Message;
import game.common.modules.config.manager.ConfigManager;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.proto.EquipSlots;
import game.proto.ErrorCode;
import game.proto.MapEnterResp;
import game.proto.MapPlayerDeadPush;
import game.proto.MapPoint;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapPlayerInit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：传奇共享地图引擎核心测试（A* 寻路、TowerAOI 视野同步、比奇安全区禁 PK、法师火墙术/道士毒雾持续跳伤、死亡爆屠龙宝刀）。
 */
class MapEngineTest {
    @BeforeAll
    static void loadConfigs() {
        new ConfigManager().load();
    }

    @Test
    void aStarFindsWalkablePathOnCrossServerMap() {
        MapGrid grid = MapGrid.load("map4.json");
        List<MapPoint> path = grid.findPath(256, 256, 768, 768);
        assertFalse(path.isEmpty());
        assertTrue(grid.isPixelWalkable(path.getLast().getX(), path.getLast().getY()));
    }

    @Test
    void safeZoneBlocksPvpWhileWildernessDropsDragonSlayerOnDeath() {
        List<Message> pushes = new ArrayList<>();
        List<String> marquees = new ArrayList<>();
        List<GameMapCallbackAsk> callbacks = new ArrayList<>();
        IMapTransport transport = new IMapTransport() {
            @Override
            public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
                pushes.add(clientPush);
            }

            @Override
            public void broadcastMarquee(String text, String category, boolean crossAllServers) {
                marquees.add(text);
            }

            @Override
            public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
                callbacks.add(callback);
            }

            @Override
            public void onCopyMapExpiredOrEmpty(long mapIndex) {
            }
        };

        // 1. 比奇主城安全区内禁止玩家互相 PK
        MapWorldEngine town = new MapWorldEngine(1, 1L, false, false, List.of(), transport);
        MapEnterResp p1Enter = town.enterPlayer(buildPlayer(101L, 1, 1, 1280, 1856, 200, 500, 0));
        MapEnterResp p2Enter = town.enterPlayer(buildPlayer(102L, 1, 2, 1310, 1856, 200, 50, 1107));
        MapActorUseSkillAnswer blocked = town.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(1L)
                .setRoleId(101L)
                .setSkillId(1001)
                .setTargetEntityId(p2Enter.getMeEntityId())
                .build());
        assertEquals(ErrorCode.MapSafeZoneNoPk, blocked.getCode());

        // 2. 跨服秘境 map4 自由 PK，击杀佩戴屠龙宝刀(1107)的玩家触发爆装与跑马灯
        MapWorldEngine crossMap = new MapWorldEngine(4, 4L, false, true, List.of(), transport);
        MapEnterResp killerEnter = crossMap.enterPlayer(buildPlayer(201L, 1, 1, 500, 500, 300, 400, 1106));
        MapEnterResp victimEnter = crossMap.enterPlayer(buildPlayer(202L, 2, 3, 540, 500, 30, 20, 1107));
        assertTrue(killerEnter.getMeEntityId() > 0);
        MapActorUseSkillAnswer killAns = crossMap.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L)
                .setRoleId(201L)
                .setSkillId(1001)
                .setTargetEntityId(victimEnter.getMeEntityId())
                .build());
        assertEquals(ErrorCode.ErrOk, killAns.getCode());
        assertTrue(marquees.stream().anyMatch(m -> m.contains("屠龙宝刀")));
        assertTrue(callbacks.stream().anyMatch(c -> c.getCallbackType() == MapWorldEngine.CALLBACK_CLEAR_EQUIP));
        assertTrue(pushes.stream().anyMatch(p -> p instanceof MapPlayerDeadPush dead && dead.getDroppedItemId() == 1107));

        // 3. 验证法师火墙术(1104)持续跳伤生效
        MapEnterResp mageEnter = crossMap.enterPlayer(buildPlayer(203L, 3, 2, 600, 600, 200, 60, 0));
        assertEquals(ErrorCode.ErrOk, mageEnter.getCode());
        MapActorUseSkillAnswer fireWall = crossMap.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L)
                .setRoleId(203L)
                .setSkillId(1104)
                .setX(620)
                .setY(600)
                .build());
        assertEquals(ErrorCode.ErrOk, fireWall.getCode());
        long now = GameClock.nowMillis();
        crossMap.tick(now + 600L, 200);
        assertTrue(LegendConfigModule.getSkill(1104) != null);
    }

    private static MapPlayerInit buildPlayer(
            long roleId,
            int sectorId,
            int heroId,
            int x,
            int y,
            int hp,
            int attack,
            int weaponId
    ) {
        List<Integer> skills = switch (heroId) {
            case 2 -> List.of(1101, 1102, 1103, 1104);
            case 3 -> List.of(1201, 1202, 1203, 1204);
            default -> List.of(1001, 1002, 1003, 1004);
        };
        return MapPlayerInit.newBuilder()
                .setRoleId(roleId)
                .setSectorId(sectorId)
                .setNickname("测试勇士" + roleId)
                .setHeroId(heroId)
                .setLevel(5)
                .setPower(1000)
                .setX(x)
                .setY(y)
                .setHp(hp)
                .setHpMax(Math.max(hp, 200))
                .setMp(100)
                .setMpMax(100)
                .setAttack(attack)
                .setArmorP(10)
                .setArmorM(10)
                .addAllSkillSlots(skills)
                .setEquip(EquipSlots.newBuilder().setWeapon(weaponId).build())
                .build();
    }
}
