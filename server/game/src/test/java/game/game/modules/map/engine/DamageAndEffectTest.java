package game.game.modules.map.engine;

import com.google.protobuf.Message;
import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.NumericType;
import game.common.modules.config.manager.ConfigManager;
import game.common.time.GameClock;
import game.game.modules.map.engine.buff.BuffAddResult;
import game.game.modules.map.engine.effect.EffectContext;
import game.proto.EquipSlots;
import game.proto.ErrorCode;
import game.proto.SkillHitEffect;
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
 功能：伤害结算与核心效果单元测试（护盾吸收与破碎触发圣光爆发、无敌/霸体免疫、双反伤防死循环、断头斩击杀刷CD、不屈意志致死拦截）。
 */
class DamageAndEffectTest {
    @BeforeAll
    static void loadConfigs() {
        new ConfigManager().load();
    }

    @Test
    void shieldAbsorbsDamageAndTriggersRemoveBurstWhenBroken() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(1L, 1, 500, 500, 2000, 200, List.of(1001, 1002, 1003, 1004, 1005)));
        scene.enterPlayer(playerInit(2L, 6, 540, 500, 1000, 50, List.of(1501, 1502, 1503, 1504, 1505, 1506)));
        MapPlayerEntity attacker = scene.getModObjs().getPlayer(1L);
        MapPlayerEntity priest = scene.getModObjs().getPlayer(2L);
        long now = GameClock.nowMillis();

        // 神官开圣盾术(1503 -> Buff 1007，护盾值 = 120%攻 + 30%血 = 60 + 300 = 360)
        MapActorUseSkillAnswer shieldAns = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(2L).setSkillId(1503).build());
        assertEquals(ErrorCode.ErrOk, shieldAns.getCode());
        assertTrue(priest.getBuffs().getTotalShield() > 300);

        // 施加足以击穿护盾的 1000 点真实伤害
        List<SkillHitEffect> hits = new ArrayList<>();
        EffectContext ctx = EffectContext.forSkill(scene, attacker, priest, priest, 1001, 540, 500, now + 50, hits);
        SkillHitEffect hit = scene.getModCombat().getDamageEngine().settleDamage(
                ctx, attacker, priest, DamageType.TRUE, 1000, 0, 0, 0, false, false, false
        );
        assertTrue(hit.getAbsorbed() > 300, "护盾应优先吸收伤害");
        assertEquals(0, priest.getBuffs().getTotalShield(), "护盾击穿后应归零");
        assertFalse(priest.getBuffs().hasBuff(1007), "护盾击穿后应自动移除圣盾 Buff");
        // 圣盾破碎触发 removeEffects 214（圣光爆发），攻击者应受到伤害并被挂圣光减速(2006)
        assertTrue(attacker.getHp() < 2000, "圣盾破碎应触发圣光爆发伤害周围敌人");
        assertTrue(attacker.getBuffs().hasBuff(2006), "圣光爆发应附加圣光减速 2006");
    }

    @Test
    void invincibleAndSuperArmorImmuneAndDualReflectDoesNotLoop() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(10L, 1, 500, 500, 3000, 150, List.of(1001, 1005)));
        scene.enterPlayer(playerInit(11L, 1, 540, 500, 3000, 150, List.of(1001, 1005)));
        MapPlayerEntity p1 = scene.getModObjs().getPlayer(10L);
        MapPlayerEntity p2 = scene.getModObjs().getPlayer(11L);
        long now = GameClock.nowMillis();

        // 霸体(1002) 免疫硬控眩晕(3001)
        p2.getBuffs().addBuff(scene, p2, 1002, 1, 0, now, 0, null);
        assertEquals(BuffAddResult.IMMUNE, p2.getBuffs().addBuff(scene, p1, 3001, 1, 0, now, 0, null));
        assertFalse(p2.isStunned());

        // 无敌(1006) 免疫一切伤害与负面 Buff
        p2.getBuffs().addBuff(scene, p2, 1006, 1, 0, now, 0, null);
        assertEquals(BuffAddResult.IMMUNE, p2.getBuffs().addBuff(scene, p1, 2003, 1, 0, now, 0, null));
        EffectContext invCtx = EffectContext.forSkill(scene, p1, p2, p2, 1001, 540, 500, now, new ArrayList<>());
        SkillHitEffect invHit = scene.getModCombat().getDamageEngine().settleDamage(
                invCtx, p1, p2, DamageType.PHYS, 500, 0, 0, 0, false, false, false
        );
        assertTrue(invHit.getIsImmune());
        assertEquals(3000, p2.getHp());

        // 双人互开荆棘反甲(1005: REFLECT_PCT +350)，互砍一次仅反伤一次不死循环
        p2.getBuffs().clearAllCombatBuffs(scene, now);
        p1.getBuffs().addBuff(scene, p1, 1005, 1, 0, now, 0, null);
        p2.getBuffs().addBuff(scene, p2, 1005, 1, 0, now, 0, null);
        List<SkillHitEffect> reflectHits = new ArrayList<>();
        EffectContext ctx = EffectContext.forSkill(scene, p1, p2, p2, 1001, 540, 500, now, reflectHits);
        SkillHitEffect mainHit = scene.getModCombat().getDamageEngine().settleDamage(
                ctx, p1, p2, DamageType.TRUE, 200, 0, 0, 0, false, false, false
        );
        List<SkillHitEffect> reflects = reflectHits.stream().filter(SkillHitEffect::getIsReflect).toList();
        assertEquals(1, reflects.size(), "反伤只能结算一次不可互相循环");
        assertEquals(3000 - mainHit.getValue(), p2.getHp());
        assertEquals(3000 - reflects.getFirst().getValue(), p1.getHp());
        assertTrue(reflects.getFirst().getValue() >= 60 && reflects.getFirst().getValue() <= 80);
    }

    @Test
    void unyieldingPassivePreventsFatalDamageAndGrantsInvincibleShield() {
        MapWorldEngine scene = newScene();
        // 战士携带被动 1006(不屈意志 -> Buff 4002)
        scene.enterPlayer(playerInit(20L, 1, 500, 500, 1000, 100, List.of(1001, 1006)));
        scene.enterPlayer(playerInit(21L, 4, 540, 500, 1000, 500, List.of(1301, 1305)));
        MapPlayerEntity warrior = scene.getModObjs().getPlayer(20L);
        MapPlayerEntity assassin = scene.getModObjs().getPlayer(21L);
        assertTrue(warrior.getBuffs().hasBuff(4002), "进图时应自动挂载不屈意志被动 Buff 4002");

        // 遭受 5000 点致命真伤：不屈拦截致死，保留 1 血，获得不屈无敌(1008)与不屈护盾(1009)
        EffectContext ctx = EffectContext.forSkill(scene, assassin, warrior, warrior, 1301, 500, 500, GameClock.nowMillis(), new ArrayList<>());
        SkillHitEffect hit = scene.getModCombat().getDamageEngine().settleDamage(
                ctx, assassin, warrior, DamageType.TRUE, 5000, 0, 0, 0, false, false, false
        );
        assertFalse(hit.getKilled());
        assertEquals(1, warrior.getHp());
        assertTrue(warrior.getBuffs().hasBuff(1008));
        assertTrue(warrior.getBuffs().hasBuff(1009));
        assertTrue(warrior.getNumeric().hasState(NumericType.STATE_INVINCIBLE));
        assertEquals(400, warrior.getBuffs().getTotalShield());
    }

    @Test
    void executeKillResetsGuillotineCooldown() {
        MapWorldEngine scene = newScene();
        scene.enterPlayer(playerInit(30L, 4, 500, 500, 2000, 500, List.of(1301, 1305)));
        scene.enterPlayer(playerInit(31L, 2, 540, 500, 50, 50, List.of(1101)));
        MapPlayerEntity assassin = scene.getModObjs().getPlayer(30L);
        MapPlayerEntity victim = scene.getModObjs().getPlayer(31L);
        // 避免闪避导致测试偶发失败
        victim.getNumeric().setBase(NumericType.DODGE_RATE, 0);

        MapActorUseSkillAnswer ans = scene.useSkill(MapActorUseSkillAsk.newBuilder()
                .setMapIndex(4L).setRoleId(30L).setSkillId(1305).setTargetEntityId(victim.getEntityId()).build());
        assertEquals(ErrorCode.ErrOk, ans.getCode());
        assertTrue(victim.isDead());
        // 断头斩击杀触发 Buff 1013 -> 刷新断头斩 CD 归零
        assertEquals(0L, assassin.getSkillState().getSkillCdEnd(1305), "断头斩击杀后应立即刷新本技能冷却");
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
