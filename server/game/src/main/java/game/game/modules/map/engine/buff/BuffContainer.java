package game.game.modules.map.engine.buff;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.DispelBuffParam;
import game.common.xls.BuffConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.BuffChangeOp;
import game.proto.MapBuffChange;
import game.proto.MapBuffSnapshot;
import game.proto.MapSkillTickPush;
import game.proto.SkillHitEffect;
import game.rpc.proto.SavedBuffInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：实体 Buff 生命周期容器（统一管理免疫/互斥/覆盖/叠层/共存/周期 Tick/护盾吸收/驱散/死亡清理与跨服持久化）。
 */
public final class BuffContainer {
    public record PendingBuffChange(int broadcastType, MapBuffChange change) {
    }

    private final MapEntityBase owner;
    private final Map<Integer, BuffInstance> instanceId2BuffMap = new LinkedHashMap<>();
    private final List<ShieldEntry> shieldEntries = new ArrayList<>();
    private final List<PendingBuffChange> pendingChanges = new ArrayList<>();

    public BuffContainer(MapEntityBase owner) {
        this.owner = owner;
    }

    /*
     功能：向目标实体施加 Buff，依次执行免疫校验、互斥/覆盖、共存策略、可回滚效果登记与调度器挂载。
     */
    public BuffAddResult addBuff(
            MapWorldEngine scene,
            MapEntityBase source,
            int buffConfigId,
            int addLayer,
            int durationOverrideMs,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        // 1. 校验 Buff 配置有效及目标免控/无敌/互斥状态
        BuffConfig config = CombatConfigModule.getBuff(buffConfigId);
        if (config == null) {
            return BuffAddResult.REJECTED;
        }
        boolean hostile = source != null && source != owner && scene.getModCombat().isHostile(source, owner);
        if (hostile && (config.category == 2 || config.category == 3)
                && owner.getNumeric().hasState(NumericType.STATE_INVINCIBLE)) {
            return BuffAddResult.IMMUNE;
        }
        if (config.category == 3 && owner.getNumeric().hasState(NumericType.STATE_SUPER_ARMOR)) {
            return BuffAddResult.IMMUNE;
        }
        for (int mutexId : config.mutexBuffIds) {
            if (hasBuff(mutexId)) {
                return BuffAddResult.REJECTED;
            }
        }

        // 2. 先移除所有被当前 Buff 覆盖的旧 Buff（OVERLAY 不触发 expireEffects）
        for (int overlayId : config.overlayBuffIds) {
            removeAllByConfigId(scene, overlayId, BuffRemoveReason.OVERLAY, nowMillis, chainDepth, outHits);
        }

        // 3. 解析有效持续时长、来源身份并查找已存在的同配置 Buff 实例
        int durationMs = durationOverrideMs > 0 ? durationOverrideMs : config.durationMs;
        int sourceEntityId = source != null ? source.getEntityId() : 0;
        long sourceRoleId = (source instanceof MapPlayerEntity sourcePlayer) ? sourcePlayer.getRoleId() : 0L;
        int deltaLayer = Math.max(1, addLayer);
        BuffInstance existing = findFirstByConfigId(buffConfigId);

        if (existing != null) {
            switch (config.coexist) {
                case 4 -> {
                    // 共存=4：已存在时拒绝覆盖
                    return BuffAddResult.REJECTED;
                }
                case 3 -> {
                    // 共存=3：先移除旧实例再重新施加
                    removeAllByConfigId(scene, buffConfigId, BuffRemoveReason.OVERLAY, nowMillis, chainDepth, outHits);
                }
                case 2 -> {
                    // 共存=2：仅刷新持续时长与来源
                    scene.getScheduler().cancel(existing.getExpireTaskId());
                    existing.setExpireTaskId(0L);
                    existing.setSourceEntityId(sourceEntityId);
                    existing.setSourceRoleId(sourceRoleId);
                    existing.refreshDuration(nowMillis, durationMs);
                    scheduleExpire(scene, existing);
                    recordChange(scene, config.broadcastType, buildChange(BuffChangeOp.BuffOpUpdate, existing, ""));
                    return BuffAddResult.UPDATED;
                }
                case 1 -> {
                    // 共存=1：叠加层数并刷新时长，层数变化时原子回滚并重算 addEffects
                    int oldLayer = existing.getLayer();
                    int newLayer = Math.min(config.maxLayer, oldLayer + deltaLayer);
                    scene.getScheduler().cancel(existing.getExpireTaskId());
                    existing.setExpireTaskId(0L);
                    existing.setSourceEntityId(sourceEntityId);
                    existing.setSourceRoleId(sourceRoleId);
                    existing.refreshDuration(nowMillis, durationMs);
                    if (newLayer != oldLayer) {
                        existing.revertAll();
                        existing.setLayer(newLayer);
                        applyAddEffects(scene, source, existing, nowMillis, chainDepth, outHits);
                        owner.clampHpMpToMax();
                    }
                    scheduleExpire(scene, existing);
                    recordChange(scene, config.broadcastType, buildChange(BuffChangeOp.BuffOpUpdate, existing, ""));
                    checkMaxLayerTrigger(scene, source, existing, nowMillis, chainDepth, outHits);
                    return BuffAddResult.UPDATED;
                }
                default -> {
                    // 共存=0：独立多实例共存，继续创建新实例
                }
            }
        }

        // 4. 创建新 Buff 实例、执行 addEffects、挂载到期/周期调度器并检查满层引爆
        int instanceId = scene.getModBuff().allocateBuffInstanceId();
        int initialLayer = Math.min(config.maxLayer, deltaLayer);
        BuffInstance created = new BuffInstance(instanceId, config, sourceEntityId, sourceRoleId, initialLayer, nowMillis, durationMs);
        instanceId2BuffMap.put(instanceId, created);
        recordChange(scene, config.broadcastType, buildChange(BuffChangeOp.BuffOpAdd, created, ""));

        applyAddEffects(scene, source, created, nowMillis, chainDepth, outHits);
        owner.clampHpMpToMax();
        scheduleExpire(scene, created);
        scheduleNextTick(scene, created, nowMillis);
        checkMaxLayerTrigger(scene, source, created, nowMillis, chainDepth, outHits);
        return BuffAddResult.ADDED;
    }

    /*
     功能：按实例 ID 移除单个 Buff，依次取消定时器、精确回滚属性/状态/护盾、执行 removeEffects 及自然到期 expireEffects。
     */
    public boolean removeBuffByInstanceId(
            MapWorldEngine scene,
            int instanceId,
            BuffRemoveReason reason,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        BuffInstance inst = instanceId2BuffMap.get(instanceId);
        if (inst == null || inst.isRemoved()) {
            return false;
        }
        // 1. 立即标记已移除并摘除索引，防止 removeEffects/expireEffects 递归重入造成重复移除
        inst.markRemoved();
        instanceId2BuffMap.remove(instanceId);
        scene.getScheduler().cancel(inst.getExpireTaskId());
        scene.getScheduler().cancel(inst.getTickTaskId());
        inst.setExpireTaskId(0L);
        inst.setTickTaskId(0L);

        // 2. 移除关联护盾并逆序回滚全部可回滚效果，随后钳制血蓝上限并记录移除同步
        removeShield(instanceId);
        inst.revertAll();
        owner.clampHpMpToMax();
        recordChange(scene, inst.getConfig().broadcastType, buildChange(BuffChangeOp.BuffOpRemove, inst, reason.name()));

        // 3. 按移除原因执行 removeEffects，仅在 TIMEOUT 自然到期时额外执行 expireEffects
        MapEntityBase source = resolveSourceEntity(scene, inst);
        List<SkillHitEffect> targetHits = outHits != null ? outHits : new ArrayList<>();
        if (!inst.getConfig().removeEffects.isEmpty() && chainDepth < EffectContext.MAX_CHAIN_DEPTH) {
            EffectContext ctx = EffectContext.forBuff(
                    scene, source, owner, inst.getLayer(), inst.getInstanceId(),
                    inst.getExpireAtMillis(), nowMillis, chainDepth + 1, targetHits
            );
            scene.getModCombat().getEffectEngine().executeList(ctx, inst.getConfig().removeEffects, null);
        }
        if (reason == BuffRemoveReason.TIMEOUT
                && !inst.getConfig().expireEffects.isEmpty()
                && chainDepth < EffectContext.MAX_CHAIN_DEPTH) {
            EffectContext ctx = EffectContext.forBuff(
                    scene, source, owner, inst.getLayer(), inst.getInstanceId(),
                    inst.getExpireAtMillis(), nowMillis, chainDepth + 1, targetHits
            );
            scene.getModCombat().getEffectEngine().executeList(ctx, inst.getConfig().expireEffects, null);
        }
        if (outHits == null && !targetHits.isEmpty()) {
            scene.getModAoi().sendToAoi(owner, MapSkillTickPush.newBuilder()
                    .setCasterId(inst.getSourceEntityId())
                    .setSkillId(0)
                    .setBuffConfigId(inst.getConfig().id)
                    .setX((int) Math.round(owner.getX()))
                    .setY((int) Math.round(owner.getY()))
                    .addAllHits(targetHits)
                    .build());
        }
        return true;
    }

    /*
     功能：按配置 ID 移除实体身上所有匹配 Buff 实例。
     */
    public int removeAllByConfigId(
            MapWorldEngine scene,
            int buffConfigId,
            BuffRemoveReason reason,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        List<Integer> matchedIds = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (inst.getConfig().id == buffConfigId && !inst.isRemoved()) {
                matchedIds.add(inst.getInstanceId());
            }
        }
        int removedCount = 0;
        for (int instId : matchedIds) {
            if (removeBuffByInstanceId(scene, instId, reason, nowMillis, chainDepth, outHits)) {
                removedCount++;
            }
        }
        return removedCount;
    }

    /*
     功能：按驱散类型与最大数量驱散 dispelPriority > 0 的 Buff（原因 DISPEL，不触发 expireEffects）。
     */
    public int dispel(
            MapWorldEngine scene,
            DispelBuffParam.DispelKind kind,
            int maxCount,
            int specificBuffId,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        List<Integer> targets = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (inst.isRemoved()) {
                continue;
            }
            BuffConfig cfg = inst.getConfig();
            if (cfg.dispelPriority <= 0) {
                continue;
            }
            if (specificBuffId > 0 && cfg.id != specificBuffId) {
                continue;
            }
            if (matchesDispelKind(cfg.category, kind)) {
                targets.add(inst.getInstanceId());
                if (targets.size() >= maxCount) {
                    break;
                }
            }
        }
        int count = 0;
        for (int instId : targets) {
            if (removeBuffByInstanceId(scene, instId, BuffRemoveReason.DISPEL, nowMillis, chainDepth, outHits)) {
                count++;
            }
        }
        return count;
    }

    /*
     功能：角色/怪物死亡时移除所有配置 deathRemove=true 的 Buff。
     */
    public void onOwnerDeath(MapWorldEngine scene, long nowMillis) {
        List<Integer> toRemove = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && inst.getConfig().deathRemove) {
                toRemove.add(inst.getInstanceId());
            }
        }
        for (int instId : toRemove) {
            removeBuffByInstanceId(scene, instId, BuffRemoveReason.DEATH, nowMillis, 0, null);
        }
    }

    /*
     功能：实体离开场景或销毁时静默清理全部 Buff 定时器与可回滚状态（不触发离图爆炸伤害）。
     */
    public void clearAllOnLeave(MapWorldEngine scene) {
        List<BuffInstance> snapshot = new ArrayList<>(instanceId2BuffMap.values());
        instanceId2BuffMap.clear();
        shieldEntries.clear();
        for (BuffInstance inst : snapshot) {
            inst.markRemoved();
            scene.getScheduler().cancel(inst.getExpireTaskId());
            scene.getScheduler().cancel(inst.getTickTaskId());
            inst.revertAll();
        }
    }

    /*
     功能：手动移除实体身上全部可移除的战斗 Buff（GM delbuff all 使用，保留被动/光环类 category 4/5）。
     */
    public int clearAllCombatBuffs(MapWorldEngine scene, long nowMillis) {
        List<Integer> toRemove = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && inst.getConfig().category != 4 && inst.getConfig().category != 5) {
                toRemove.add(inst.getInstanceId());
            }
        }
        int count = 0;
        for (int instId : toRemove) {
            if (removeBuffByInstanceId(scene, instId, BuffRemoveReason.MANUAL, nowMillis, 0, null)) {
                count++;
            }
        }
        return count;
    }

    // ==================== 护盾吸收管理 ====================

    public void addShield(int buffInstanceId, int amount, long expireAtMillis) {
        if (amount <= 0) {
            return;
        }
        removeShield(buffInstanceId);
        shieldEntries.add(new ShieldEntry(buffInstanceId, amount, expireAtMillis));
        owner.getNumeric().markAoiDirty();
    }

    public void removeShield(int buffInstanceId) {
        boolean removed = shieldEntries.removeIf(entry -> entry.getBuffInstanceId() == buffInstanceId);
        if (removed) {
            owner.getNumeric().markAoiDirty();
        }
    }

    public int getTotalShield() {
        int total = 0;
        for (ShieldEntry entry : shieldEntries) {
            total += entry.getRemainingAmount();
        }
        return total;
    }

    public int getTotalShieldMax() {
        int total = 0;
        for (ShieldEntry entry : shieldEntries) {
            total += entry.getInitialAmount();
        }
        return total;
    }

    /*
     功能：按护盾到期时间升序吸收伤害，返回总吸收量并将已击穿的护盾所属 Buff 实例 ID 写入 brokenBuffIds。
     */
    public int absorbDamage(int incomingDamage, List<Integer> brokenBuffIds) {
        if (incomingDamage <= 0 || shieldEntries.isEmpty()) {
            return 0;
        }
        shieldEntries.sort(Comparator.comparingLong(e -> e.getExpireAtMillis() > 0L ? e.getExpireAtMillis() : Long.MAX_VALUE));
        int remaining = incomingDamage;
        int totalAbsorbed = 0;
        Iterator<ShieldEntry> it = shieldEntries.iterator();
        while (it.hasNext() && remaining > 0) {
            ShieldEntry entry = it.next();
            int absorbed = entry.absorb(remaining);
            if (absorbed > 0) {
                totalAbsorbed += absorbed;
                remaining -= absorbed;
            }
            if (entry.isDepleted()) {
                it.remove();
                if (brokenBuffIds != null && entry.getBuffInstanceId() > 0) {
                    brokenBuffIds.add(entry.getBuffInstanceId());
                }
            }
        }
        if (totalAbsorbed > 0) {
            owner.getNumeric().markAoiDirty();
        }
        return totalAbsorbed;
    }

    // ==================== 查询、持久化与协议同步 ====================

    public boolean hasBuff(int buffConfigId) {
        return findFirstByConfigId(buffConfigId) != null;
    }

    public int getTotalLayers(List<Integer> buffConfigIds) {
        int layers = 0;
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && buffConfigIds.contains(inst.getConfig().id)) {
                layers += inst.getLayer();
            }
        }
        return layers;
    }

    public int getLayer(int buffConfigId) {
        int layers = 0;
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && inst.getConfig().id == buffConfigId) {
                layers += inst.getLayer();
            }
        }
        return layers;
    }

    public List<BuffInstance> getAllBuffs() {
        return List.copyOf(instanceId2BuffMap.values());
    }

    public BuffInstance findFirstByConfigId(int buffConfigId) {
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && inst.getConfig().id == buffConfigId) {
                return inst;
            }
        }
        return null;
    }

    public List<MapBuffSnapshot> toVisibleSnapshots() {
        List<MapBuffSnapshot> list = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (!inst.isRemoved() && inst.getConfig().broadcastType == 2) {
                list.add(inst.toSnapshot());
            }
        }
        return list;
    }

    public List<PendingBuffChange> drainPendingChanges() {
        if (pendingChanges.isEmpty()) {
            return List.of();
        }
        List<PendingBuffChange> drained = new ArrayList<>(pendingChanges);
        pendingChanges.clear();
        return drained;
    }

    /*
     功能：导出当前实体所有 isSave=true 的长效持久化 Buff 快照（离线暂停型保存 remainMillis，离线倒计时型保存 expireAtMillis）。
     */
    public List<SavedBuffInfo> exportPersistentBuffs(long nowMillis) {
        List<SavedBuffInfo> list = new ArrayList<>();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (inst.isRemoved() || !inst.getConfig().isSave) {
                continue;
            }
            long expireAt = inst.getExpireAtMillis();
            long remainMillis = 0L;
            if (inst.getConfig().durationMs > 0) {
                remainMillis = expireAt - nowMillis;
                if (remainMillis <= 0L) {
                    continue;
                }
            }
            list.add(SavedBuffInfo.newBuilder()
                    .setBuffConfigId(inst.getConfig().id)
                    .setLayer(inst.getLayer())
                    .setRemainMillis(inst.getConfig().offlineCountdown ? 0L : remainMillis)
                    .setExpireAtMillis(inst.getConfig().offlineCountdown ? expireAt : 0L)
                    .setSourceRoleId(inst.getSourceRoleId())
                    .build());
        }
        return list;
    }

    /*
     功能：玩家进图或重登时恢复长效持久化 Buff（自动跳过已过期项并按剩余时间挂载调度器）。
     */
    public void restorePersistentBuffs(MapWorldEngine scene, List<SavedBuffInfo> savedList, long nowMillis) {
        if (savedList == null || savedList.isEmpty()) {
            return;
        }
        for (SavedBuffInfo info : savedList) {
            BuffConfig cfg = CombatConfigModule.getBuff(info.getBuffConfigId());
            if (cfg == null || !cfg.isSave) {
                continue;
            }
            int durationOverrideMs = 0;
            if (cfg.durationMs > 0) {
                long remain = cfg.offlineCountdown
                        ? (info.getExpireAtMillis() - nowMillis)
                        : info.getRemainMillis();
                if (remain <= 0L) {
                    continue;
                }
                durationOverrideMs = (int) Math.min(Integer.MAX_VALUE, remain);
            }
            addBuff(scene, owner, cfg.id, Math.max(1, info.getLayer()), durationOverrideMs, nowMillis, 0, null);
        }
    }

    public String formatDebugSummary(long nowMillis) {
        if (instanceId2BuffMap.isEmpty()) {
            return "无";
        }
        StringBuilder sb = new StringBuilder();
        for (BuffInstance inst : instanceId2BuffMap.values()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(inst.getConfig().name).append("(").append(inst.getConfig().id).append(")");
            if (inst.getLayer() > 1) {
                sb.append("x").append(inst.getLayer());
            }
            if (inst.getExpireAtMillis() > 0L) {
                long remainMs = Math.max(0L, inst.getExpireAtMillis() - nowMillis);
                sb.append(String.format("[%.1fs]", remainMs / 1000.0));
            } else {
                sb.append("[永久]");
            }
        }
        return sb.toString();
    }

    // ==================== 内部调度与辅助方法 ====================

    private void applyAddEffects(
            MapWorldEngine scene,
            MapEntityBase source,
            BuffInstance inst,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        if (inst.getConfig().addEffects.isEmpty()) {
            return;
        }
        EffectContext ctx = EffectContext.forBuff(
                scene, source != null ? source : owner, owner,
                inst.getLayer(), inst.getInstanceId(), inst.getExpireAtMillis(),
                nowMillis, chainDepth, outHits
        );
        scene.getModCombat().getEffectEngine().executeList(ctx, inst.getConfig().addEffects, inst.getRevertEffects());
    }

    private void checkMaxLayerTrigger(
            MapWorldEngine scene,
            MapEntityBase source,
            BuffInstance inst,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        BuffConfig cfg = inst.getConfig();
        if (inst.isRemoved() || cfg.maxLayerEffects.isEmpty() || inst.getLayer() < cfg.maxLayer) {
            return;
        }
        if (chainDepth < EffectContext.MAX_CHAIN_DEPTH) {
            EffectContext ctx = EffectContext.forBuff(
                    scene, source != null ? source : owner, owner,
                    inst.getLayer(), inst.getInstanceId(), inst.getExpireAtMillis(),
                    nowMillis, chainDepth + 1, outHits
            );
            scene.getModCombat().getEffectEngine().executeList(ctx, cfg.maxLayerEffects, null);
        }
        if (cfg.resetLayerOnMax && !inst.isRemoved()) {
            removeBuffByInstanceId(scene, inst.getInstanceId(), BuffRemoveReason.MAX_LAYER, nowMillis, chainDepth, outHits);
        }
    }

    private void scheduleExpire(MapWorldEngine scene, BuffInstance inst) {
        if (inst.getExpireAtMillis() <= 0L) {
            return;
        }
        int instId = inst.getInstanceId();
        long taskId = scene.getScheduler().scheduleAt(inst.getExpireAtMillis(), () -> {
            if (inst.isRemoved()) {
                return;
            }
            removeBuffByInstanceId(scene, instId, BuffRemoveReason.TIMEOUT, inst.getExpireAtMillis(), 0, null);
        });
        inst.setExpireTaskId(taskId);
    }

    private void scheduleNextTick(MapWorldEngine scene, BuffInstance inst, long baseMillis) {
        int interval = inst.getConfig().tickIntervalMs;
        if (interval <= 0 || inst.getConfig().tickEffects.isEmpty()) {
            return;
        }
        long nextTickAt = baseMillis + interval;
        if (inst.getExpireAtMillis() > 0L && nextTickAt > inst.getExpireAtMillis()) {
            return;
        }
        int instId = inst.getInstanceId();
        long taskId = scene.getScheduler().scheduleAt(nextTickAt, () -> onBuffTick(scene, instId, nextTickAt));
        inst.setTickTaskId(taskId);
    }

    private void onBuffTick(MapWorldEngine scene, int instanceId, long nowMillis) {
        BuffInstance inst = instanceId2BuffMap.get(instanceId);
        if (inst == null || inst.isRemoved()) {
            return;
        }
        // 1. 先预排下一跳定时器（若本跳导致目标死亡或 Buff 被移除则自动失效）
        scheduleNextTick(scene, inst, nowMillis);

        // 2. 目标已死亡时暂停周期跳伤/光环脉冲（如鹰眼光环死亡期间暂停）
        if (owner.isDead()) {
            return;
        }
        MapEntityBase source = resolveSourceEntity(scene, inst);
        if (source == null) {
            return;
        }

        // 3. 执行全部 tickEffects 并向 AOI 推送周期伤害/治疗跳字
        List<SkillHitEffect> tickHits = new ArrayList<>();
        EffectContext ctx = EffectContext.forBuff(
                scene, source, owner,
                inst.getLayer(), inst.getInstanceId(), inst.getExpireAtMillis(),
                nowMillis, 0, tickHits
        );
        scene.getModCombat().getEffectEngine().executeList(ctx, inst.getConfig().tickEffects, null);
        if (!tickHits.isEmpty()) {
            scene.getModAoi().sendToAoi(owner, MapSkillTickPush.newBuilder()
                    .setCasterId(source.getEntityId())
                    .setSkillId(0)
                    .setBuffConfigId(inst.getConfig().id)
                    .setX((int) Math.round(owner.getX()))
                    .setY((int) Math.round(owner.getY()))
                    .addAllHits(tickHits)
                    .build());
        }
    }

    private MapEntityBase resolveSourceEntity(MapWorldEngine scene, BuffInstance inst) {
        if (inst.getSourceEntityId() == owner.getEntityId()) {
            return owner;
        }
        if (inst.getSourceEntityId() > 0) {
            return scene.getModObjs().getEntity(inst.getSourceEntityId());
        }
        return owner;
    }

    private void recordChange(MapWorldEngine scene, int broadcastType, MapBuffChange change) {
        if (broadcastType <= 0) {
            return;
        }
        pendingChanges.add(new PendingBuffChange(broadcastType, change));
        scene.getModBuff().markEntityDirty(owner);
    }

    private static MapBuffChange buildChange(BuffChangeOp op, BuffInstance inst, String removeReason) {
        return MapBuffChange.newBuilder()
                .setOp(op)
                .setBuffInstanceId(inst.getInstanceId())
                .setBuffConfigId(inst.getConfig().id)
                .setLayer(inst.getLayer())
                .setExpireAtMillis(inst.getExpireAtMillis())
                .setSourceEntityId(inst.getSourceEntityId())
                .setDurationMs(inst.getDurationMs())
                .setRemoveReason(removeReason != null ? removeReason : "")
                .build();
    }

    private static boolean matchesDispelKind(int category, DispelBuffParam.DispelKind kind) {
        return switch (kind) {
            case POSITIVE -> category == 1;
            case NEGATIVE -> category == 2;
            case CONTROL -> category == 3;
            case DEBUFF_ALL -> category == 2 || category == 3;
        };
    }
}
