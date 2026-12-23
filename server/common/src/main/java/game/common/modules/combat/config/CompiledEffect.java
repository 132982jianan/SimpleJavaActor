package game.common.modules.combat.config;

/*
 功能：已编译的战斗原子效果不可变对象，运行时零字符串解析直接分发至对应执行器。
 */
public record CompiledEffect(int effectId, String name, EffectType effectType, IEffectParam param) {
}
