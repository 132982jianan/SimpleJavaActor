package game.game.modules.map.engine;

import com.google.protobuf.Message;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.DispelBuffParam;
import game.common.modules.config.manager.ConfigManager;
import game.common.time.GameClock;
import game.game.modules.map.engine.buff.BuffAddResult;
import game.proto.EquipSlots;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapPlayerInit;
import game.rpc.proto.SavedBuffInfo;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：Buff 完整生命周期单元测试（叠层重算与回滚、覆盖规则、自然到期引爆 vs 驱散免爆、5 层流血大出血引爆、长效 Buff 持久化恢复）。
 */
class BuffLifecycleTest {
    @BeforeAll
    static void loadConfigs() {
        new ConfigManager().load();
    }

    @Test
    void stackingPoisonScalesModifierAndRevertsCleanly() {
        MapWorldEngine scene = newScene(new ArrayList<>(), new ArrayList<>());
        scene.enterPlayer(playerInit(1L, 500, 500, 5000, 100));
        scene.enterPlayer(playerInit(2L, 540, 500, 5000, 100));
        MapPlayerEntity caster = scene.getModObjs().getPlayer(1L);
        MapPlayerEntity target = scene.getModObjs().getPlayer(2L);
        long now = GameClock.nowMillis();

        // 破防蚀毒(2003)：每层 DMG_RED_PCT -120，最大 5 层，4000ms
        target.getBuffs().addBuff(scene, caster, 2003, 1, 0, now, 0, null);
        assertEquals(-120, target.getNumeric().getRawFinal(NumericType.DMG_RED_PCT));

        target.getBuffs().addBuff(scene, caster, 2003, 2, 0, now + 500, 0, null);
        assertEquals(3, target.getBuffs().getLayer(2003));
        assertEquals(-360, target.getNumeric().getRawFinal(NumericType.DMG_RED_PCT));

        // 推进超过 4500ms 自然到期后属性必须精确归零
        scene.tick(now + 4600, 50);
        assertEquals(0, target.getBuffs().getLayer(2003));
        assertEquals(0, target.getNumeric().getRawFinal(NumericType.DMG_RED_PCT));
    }

    @Test
    void pyroblastMarkExplodesOnTimeoutButNotOnDispel() {
        MapWorldEngine scene = newScene(new ArrayList<>(), new ArrayList<>());
        scene.enterPlayer(playerInit(10L, 500, 500, 5000, 100));
        scene.enterPlayer(playerInit(11L, 540, 500, 5000, 100));
        scene.enterPlayer(playerInit(12L, 540, 540, 5000, 100));
        MapPlayerEntity mage = scene.getModObjs().getPlayer(10L);
        MapPlayerEntity targetTimeout = scene.getModObjs().getPlayer(11L);
        MapPlayerEntity targetDispel = scene.getModObjs().getPlayer(12L);
        long now = GameClock.nowMillis();

        // 炎爆印记(2008)：4000ms 自然到期触发炎爆(216)；驱散则不爆
        targetTimeout.getBuffs().addBuff(scene, mage, 2008, 1, 0, now, 0, null);
        targetDispel.getBuffs().addBuff(scene, mage, 2008, 1, 0, now, 0, null);

        // 对 targetDispel 执行驱散，不会掉血且印记消失
        int dispelled = targetDispel.getBuffs().dispel(scene, DispelBuffParam.DispelKind.DEBUFF_ALL, 3, 0, now + 1000, 0, null);
        assertEquals(1, dispelled);
        assertFalse(targetDispel.getBuffs().hasBuff(2008));
        assertEquals(5000, targetDispel.getHp());

        // 把 targetDispel 移远避免被 targetTimeout 的范围炎爆溅射，推进到 4100ms 后 targetTimeout 爆炸掉血
        targetDispel.setPosition(1200, 1200);
        scene.getModAoi().updateEntityAoi(targetDispel, now + 1500);
        scene.tick(now + 4100, 50);
        assertFalse(targetTimeout.getBuffs().hasBuff(2008));
        assertTrue(targetTimeout.getHp() < 5000, "炎爆印记自然到期应触发范围大爆炸");
        assertEquals(5000, targetDispel.getHp(), "被驱散的目标不应受到爆炸");
    }

    @Test
    void fiveStackBleedTriggersMaxLayerBurstAndResets() {
        MapWorldEngine scene = newScene(new ArrayList<>(), new ArrayList<>());
        scene.enterPlayer(playerInit(20L, 500, 500, 10000, 100));
        scene.enterPlayer(playerInit(21L, 540, 500, 10000, 100));
        MapPlayerEntity assassin = scene.getModObjs().getPlayer(20L);
        MapPlayerEntity victim = scene.getModObjs().getPlayer(21L);
        long now = GameClock.nowMillis();

        // 流血(2001)：叠至 5 层触发大出血(8% 最大生命真伤 = 800)并自动清除(resetLayerOnMax=true)
        for (int i = 0; i < 4; i++) {
            victim.getBuffs().addBuff(scene, assassin, 2001, 1, 0, now, 0, null);
        }
        assertEquals(4, victim.getBuffs().getLayer(2001));
        assertEquals(10000, victim.getHp());

        victim.getBuffs().addBuff(scene, assassin, 2001, 1, 0, now + 100, 0, null);
        assertFalse(victim.getBuffs().hasBuff(2001), "叠满 5 层触发大出血后应自动移除流血");
        assertTrue(victim.getHp() < 9500, "5 层流血大出血应扣除约 8% 最大生命");
    }

    @Test
    void overlayAndPersistentBuffExportRestoreWorkCorrectly() {
        List<GameMapCallbackAsk> callbacks = new ArrayList<>();
        MapWorldEngine scene = newScene(new ArrayList<>(), callbacks);
        scene.enterPlayer(playerInit(30L, 500, 500, 2000, 100));
        MapPlayerEntity player = scene.getModObjs().getPlayer(30L);
        long now = GameClock.nowMillis();

        // 风之护盾(1012) 被 不屈护盾(1009，overlayBuffIds=[1012]) 覆盖
        assertEquals(BuffAddResult.ADDED, player.getBuffs().addBuff(scene, player, 1012, 1, 0, now, 0, null));
        assertTrue(player.getBuffs().hasBuff(1012));
        assertEquals(BuffAddResult.ADDED, player.getBuffs().addBuff(scene, player, 1009, 1, 0, now + 50, 0, null));
        assertFalse(player.getBuffs().hasBuff(1012), "覆盖规则应自动移除旧护盾 1012");
        assertTrue(player.getBuffs().hasBuff(1009));

        // 施加长效持久化战意药剂(9001: isSave=true, offlineCountdown=false, ATTACK +10%)
        player.getBuffs().addBuff(scene, player, 9001, 1, 0, now + 100, 0, null);
        assertEquals(110, player.getAttack());

        // 离图导出仅保留 isSave=true 的 9001
        scene.leavePlayer(30L);
        GameMapCallbackAsk syncCb = callbacks.stream()
                .filter(c -> c.getCallbackType() == MapWorldEngine.CALLBACK_SYNC_STATE && c.getSavedBuffsValid())
                .findFirst()
                .orElseThrow();
        assertEquals(1, syncCb.getSavedBuffsCount());
        SavedBuffInfo saved = syncCb.getSavedBuffs(0);
        assertEquals(9001, saved.getBuffConfigId());
        assertTrue(saved.getRemainMillis() > 0L);

        // 重新进图携带 savedBuffs，自动恢复 9001 且攻击力恢复为 110
        MapPlayerInit reEnterInit = playerInit(30L, 500, 500, 2000, 100).toBuilder()
                .addSavedBuffs(saved)
                .build();
        scene.enterPlayer(reEnterInit);
        MapPlayerEntity reEntered = scene.getModObjs().getPlayer(30L);
        assertTrue(reEntered.getBuffs().hasBuff(9001));
        assertEquals(110, reEntered.getAttack());
    }

    private static MapWorldEngine newScene(List<Message> pushes, List<GameMapCallbackAsk> callbacks) {
        return new MapWorldEngine(4, 4L, false, true, List.of(), new IMapTransport() {
            @Override
            public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
                pushes.add(clientPush);
            }

            @Override
            public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            }

            @Override
            public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
                callbacks.add(callback);
            }

            @Override
            public void onCopyMapExpiredOrEmpty(long mapIndex) {
            }
        });
    }

    private static MapPlayerInit playerInit(long roleId, int x, int y, int hp, int attack) {
        return MapPlayerInit.newBuilder()
                .setRoleId(roleId)
                .setSectorId(1)
                .setNickname("测试者" + roleId)
                .setHeroId(1)
                .setLevel(5)
                .setPower(1000)
                .setX(x)
                .setY(y)
                .setHp(hp)
                .setHpMax(hp)
                .setMp(200)
                .setMpMax(200)
                .setAttack(attack)
                .setArmorP(0)
                .setArmorM(0)
                .addAllLearnedSkills(List.of(1001, 1002, 1003, 1004, 1005, 1006))
                .addAllSkillSlots(List.of(1001, 1002, 1003, 1004, 1005, 0))
                .setEquip(EquipSlots.getDefaultInstance())
                .build();
    }
}
