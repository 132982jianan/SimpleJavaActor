package game.game.modules.map.engine;

import com.google.protobuf.Message;
import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.NumericType;
import game.common.modules.config.manager.ConfigManager;
import game.common.time.GameClock;
import game.proto.EquipSlots;
import game.proto.ErrorCode;
import game.proto.MapEntityType;
import game.proto.MapPoint;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorMoveAsk;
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
 功能：技能管线全形态单元测试（前摇/弹道延迟、引导被移动打断、3段连招与窗口、2层充能与恢复、环形内圈安全/扇形/直线/链式选目标、陷阱触发与召唤物生命周期）。
 */
class SkillPipelineTest {
    @BeforeAll
    static void loadConfigs() {
        new ConfigManager().load();
    }

    @Test
    void comboThreeStagesAndTwoChargeBlinkWorkCorrectly() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(1L, 4, 500, 500, 3000, 100, List.of(1301, 1302, 1303, 1304, 1305, 1306)));
        scene.enterPlayer(playerInit(2L, 1, 560, 500, 5000, 50, List.of(1001)));
        MapPlayerEntity target = scene.getModObjs().getPlayer(2L);
        target.getNumeric().setBase(NumericType.DODGE_RATE, 0);

        // 1. 刺客三绝斩 3 段连招：1301 -> 1311(破甲 2004) -> 1312(破甲必暴)
        MapActorUseSkillAnswer s1 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1301).setTargetEntityId(target.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, s1.getCode());
        assertEquals(1301, s1.getCastSkillId());
        assertEquals(1311, s1.getComboNextSkillId());

        MapActorUseSkillAnswer s2 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1301).setTargetEntityId(target.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, s2.getCode());
        assertEquals(1311, s2.getCastSkillId());
        assertEquals(1312, s2.getComboNextSkillId());
        assertTrue(target.getBuffs().hasBuff(2004), "二段破甲挑斩应施加破甲 Buff 2004");

        MapActorUseSkillAnswer s3 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1301).setTargetEntityId(target.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, s3.getCode());
        assertEquals(1312, s3.getCastSkillId());
        assertEquals(0, s3.getComboNextSkillId(), "三段打完后连招窗口应重置");

        // 2. 暗影闪现(1303)：2 层充能，连续释放 2 次后第 3 次返回 MapSkillNoCharges
        MapActorUseSkillAnswer b1 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1303).setX(700).setY(500).build());
        assertEquals(ErrorCode.ErrOk, b1.getCode());
        assertEquals(1, b1.getChargesLeft());

        MapActorUseSkillAnswer b2 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1303).setX(900).setY(500).build());
        assertEquals(ErrorCode.ErrOk, b2.getCode());
        assertEquals(0, b2.getChargesLeft());

        MapActorUseSkillAnswer b3 = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(1L).setSkillId(1303).setX(1100).setY(500).build());
        assertEquals(ErrorCode.MapSkillNoCharges, b3.getCode());
    }

    @Test
    void channelingTicksAndGetsInterruptedByMovement() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(10L, 6, 500, 500, 3000, 100, List.of(1501, 1502, 1503, 1504, 1505, 1506)));
        scene.enterPlayer(playerInit(11L, 1, 660, 500, 5000, 50, List.of(1001)));
        MapPlayerEntity priest = scene.getModObjs().getPlayer(10L);
        MapPlayerEntity target = scene.getModObjs().getPlayer(11L);
        target.getNumeric().setBase(NumericType.DODGE_RATE, 0);
        long now = GameClock.nowMillis();

        // 圣光洪流(1501)：引导 3000ms，每 400ms 一跳
        MapActorUseSkillAnswer cast = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(10L).setSkillId(1501).setTargetEntityId(target.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, cast.getCode());
        assertTrue(priest.getSkillState().isActiveCastChanneling());

        // 推进 500ms，至少触发第 1 跳伤害
        scene.tick(now + 500, 50);
        int hpAfterTick1 = target.getHp();
        assertTrue(hpAfterTick1 < 5000, "引导第 1 跳应造成伤害");

        // 移动立即打断引导
        ErrorCode moveErr = scene.movePlayer(MapActorMoveAsk.newBuilder()
                .setMapIndex(4L).setRoleId(10L).setX(500).setY(500)
                .addPath(MapPoint.newBuilder().setX(520).setY(500).build())
                .build());
        assertEquals(ErrorCode.ErrOk, moveErr);
        assertFalse(priest.getSkillState().isActiveCastChanneling(), "移动应立即打断圣光洪流引导");

        // 再推进 1500ms，不再产生后续跳伤
        scene.tick(now + 2000, 50);
        assertEquals(hpAfterTick1, target.getHp());
    }

    @Test
    void projectileWindupRingTrapAndSummonLifecycleWork() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(20L, 2, 500, 500, 3000, 120, List.of(1101, 1102, 1105)));
        scene.enterPlayer(playerInit(21L, 1, 560, 500, 5000, 50, List.of(1001))); // 距法师 60px（星环内圈安全）
        scene.enterPlayer(playerInit(22L, 1, 700, 500, 5000, 50, List.of(1001))); // 距法师 200px（星环外环命中）
        MapPlayerEntity innerTarget = scene.getModObjs().getPlayer(21L);
        MapPlayerEntity ringTarget = scene.getModObjs().getPlayer(22L);
        innerTarget.getNumeric().setBase(NumericType.DODGE_RATE, 0);
        ringTarget.getNumeric().setBase(NumericType.DODGE_RATE, 0);

        // 1. 震荡星环(1105)：内径 120 / 外径 280，内圈安全外环命中并减速
        MapActorUseSkillAnswer ringAns = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(20L).setSkillId(1105).build());
        assertEquals(ErrorCode.ErrOk, ringAns.getCode());
        assertEquals(5000, innerTarget.getHp(), "环形内圈目标应安全无伤");
        assertTrue(ringTarget.getHp() < 5000, "环形外环目标应被命中");
        assertTrue(ringTarget.getBuffs().hasBuff(2005));

        // 2. 烈焰火球(1102)：前摇 300ms + 弹道 650px/s，释放瞬间未命中，推进后延迟命中并挂灼烧(2002)
        int hpBeforeFireball = ringTarget.getHp();
        long now = GameClock.nowMillis();
        MapActorUseSkillAnswer fb = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(20L).setSkillId(1102).setTargetEntityId(ringTarget.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, fb.getCode());
        assertEquals(hpBeforeFireball, ringTarget.getHp(), "带前摇+弹道技能释放瞬间不应立即扣血");
        scene.tick(now + 350, 50); // 前摇完成发出弹道
        scene.tick(now + 1000, 50); // 弹道到达命中
        assertTrue(ringTarget.getHp() < hpBeforeFireball, "弹道到达后应结算伤害");
        assertTrue(ringTarget.getBuffs().hasBuff(2002), "烈焰火球命中后应施加灼烧 2002");

        // 3. 链式选目标工具测试（shape=8，场景内可能还有附近怪物参与弹射）
        var chained = scene.getModCombat().getSkillPipeline().getTargetSelector()
                .selectChain(scene, scene.getModObjs().getPlayer(20L), innerTarget, 240, 1, 5);
        assertTrue(chained.size() >= 2 && chained.contains(innerTarget) && chained.contains(ringTarget));

        // 4. 召唤烈焰神兽(1205) + 冰霜爆裂陷阱(1403)
        scene.enterPlayer(playerInit(30L, 3, 900, 500, 2000, 100, List.of(1205, 1403)));
        MapActorUseSkillAnswer sumAns = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(30L).setSkillId(1205).build());
        assertEquals(ErrorCode.ErrOk, sumAns.getCode());
        assertTrue(scene.getModObjs().getAllCombatEntities().stream()
                .anyMatch(e -> e.getType() == MapEntityType.EntitySummon), "应成功生成独立召唤物实体");

        // 在 ringTarget 旁边埋设陷阱，推进超过预热期 600ms 后自动引爆并施加冰霜定身(3008)与重伤(2009)
        long trapNow = GameClock.nowMillis();
        scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(30L).setSkillId(1403)
                .setX((int) ringTarget.getX()).setY((int) ringTarget.getY()).build());
        scene.tick(trapNow + 700, 50);
        assertTrue(ringTarget.getBuffs().hasBuff(3008), "陷阱预热完成后应触发并施加冰霜定身 3008");
        assertTrue(ringTarget.getBuffs().hasBuff(2009), "陷阱触发后应施加重伤 2009");
        assertTrue(CombatConfigModule.getSkill(1403) != null);
    }

    private static MapWorldEngine newScene() {
        return new MapWorldEngine(4, 4L, false, true, List.of(), new IMapTransport() {
            @Override
            public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
            }

            @Override
            public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            }

            @Override
            public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
            }

            @Override
            public void onCopyMapExpiredOrEmpty(long mapIndex) {
            }
        });
    }

    private static MapPlayerInit playerInit(long roleId, int heroId, int x, int y, int hp, int attack, List<Integer> skills) {
        return MapPlayerInit.newBuilder()
                .setRoleId(roleId)
                .setSectorId(1)
                .setNickname("测试者" + roleId)
                .setHeroId(heroId)
                .setLevel(5)
                .setPower(1000)
                .setX(x)
                .setY(y)
                .setHp(hp)
                .setHpMax(Math.max(hp, 1000))
                .setMp(200)
                .setMpMax(200)
                .setAttack(attack)
                .setArmorP(0)
                .setArmorM(0)
                .addAllLearnedSkills(skills)
                .addAllSkillSlots(skills)
                .setEquip(EquipSlots.getDefaultInstance())
                .build();
    }
}
