package game.common.modules.combat.config;

import lombok.AllArgsConstructor;
import lombok.Getter;

/*
 功能：伤害类型枚举（物理/魔法/真实伤害，数值编码与协议 SkillHitEffect.damageType 一致）。
 */
@Getter
@AllArgsConstructor
public enum DamageType {
    PHYS(1),
    MAGIC(2),
    TRUE(3);

    private final int code;
}
