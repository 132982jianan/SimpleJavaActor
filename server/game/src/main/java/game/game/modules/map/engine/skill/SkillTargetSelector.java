package game.game.modules.map.engine.skill;

import game.common.xls.SkillConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapWorldEngine;
import game.proto.MapEntityType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/*
 功能：8 种几何技能选目标引擎（1自身 / 2单体 / 3自身圆 / 4目标落点圆 / 5扇形 / 6直线矩形 / 7环形 / 8链式）。
 */
public final class SkillTargetSelector {
    /*
     功能：按技能几何形状、阵营过滤与最大目标数上限筛选命中目标列表。
     */
    public List<MapEntityBase> selectTargets(
            MapWorldEngine scene,
            MapEntityBase caster,
            SkillConfig skill,
            MapEntityBase lockedTarget,
            double castX,
            double castY
    ) {
        if (caster == null || skill == null) {
            return List.of();
        }
        int maxTargets = Math.max(1, skill.maxTargets);
        List<Integer> params = skill.shapeParams;

        return switch (skill.selectShape) {
            case 1 -> matchesFaction(scene, caster, caster, skill.targetFaction) ? List.of(caster) : List.of();
            case 2 -> {
                MapEntityBase single = lockedTarget;
                if (single == null && (skill.targetFaction == 2 || skill.targetFaction == 4)) {
                    single = caster;
                }
                if (single != null && !single.isDead() && matchesFaction(scene, caster, single, skill.targetFaction)) {
                    yield List.of(single);
                }
                yield List.of();
            }
            case 3 -> {
                int radius = getParam(params, 0, 180);
                yield selectInCircle(scene, caster, caster.getX(), caster.getY(), radius, skill.targetFaction, maxTargets);
            }
            case 4 -> {
                int radius = getParam(params, 0, 150);
                double cx = (skill.releaseType == 2 && lockedTarget != null) ? lockedTarget.getX() : castX;
                double cy = (skill.releaseType == 2 && lockedTarget != null) ? lockedTarget.getY() : castY;
                yield selectInCircle(scene, caster, cx, cy, radius, skill.targetFaction, maxTargets);
            }
            case 5 -> {
                int radius = getParam(params, 0, 220);
                int angleDeg = getParam(params, 1, 120);
                yield selectInSector(scene, caster, castX, castY, radius, angleDeg, skill.targetFaction, maxTargets);
            }
            case 6 -> {
                int length = getParam(params, 0, 420);
                int halfWidth = getParam(params, 1, 50);
                yield selectInLineRect(scene, caster, castX, castY, length, halfWidth, skill.targetFaction, maxTargets);
            }
            case 7 -> {
                int innerRadius = getParam(params, 0, 100);
                int outerRadius = getParam(params, 1, 280);
                yield selectInRing(scene, caster, caster.getX(), caster.getY(), innerRadius, outerRadius, skill.targetFaction, maxTargets);
            }
            case 8 -> {
                int bounceRadius = getParam(params, 0, 240);
                int bounceCount = Math.min(maxTargets, getParam(params, 1, maxTargets));
                yield selectChain(scene, caster, lockedTarget, bounceRadius, skill.targetFaction, bounceCount);
            }
            default -> List.of();
        };
    }

    public List<MapEntityBase> selectInCircle(
            MapWorldEngine scene,
            MapEntityBase caster,
            double centerX,
            double centerY,
            int radius,
            int faction,
            int maxTargets
    ) {
        List<MapEntityBase> result = new ArrayList<>();
        double r2 = (double) radius * radius;
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(centerX, centerY, radius + 32)) {
            if (!isEligible(scene, caster, candidate, faction)) {
                continue;
            }
            double dx = candidate.getX() - centerX;
            double dy = candidate.getY() - centerY;
            if (dx * dx + dy * dy <= r2) {
                result.add(candidate);
            }
        }
        return sortAndCap(result, centerX, centerY, maxTargets);
    }

    public List<MapEntityBase> selectInSector(
            MapWorldEngine scene,
            MapEntityBase caster,
            double dirX,
            double dirY,
            int radius,
            int angleDeg,
            int faction,
            int maxTargets
    ) {
        double[] dir = normalizeDirection(caster.getX(), caster.getY(), dirX, dirY);
        double cosHalf = Math.cos(Math.toRadians(angleDeg / 2.0));
        double r2 = (double) radius * radius;
        List<MapEntityBase> result = new ArrayList<>();
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(caster.getX(), caster.getY(), radius + 32)) {
            if (!isEligible(scene, caster, candidate, faction)) {
                continue;
            }
            double dx = candidate.getX() - caster.getX();
            double dy = candidate.getY() - caster.getY();
            double d2 = dx * dx + dy * dy;
            if (d2 > r2) {
                continue;
            }
            double dist = Math.sqrt(d2);
            if (dist < 1e-3 || (dx * dir[0] + dy * dir[1]) / dist >= cosHalf) {
                result.add(candidate);
            }
        }
        return sortAndCap(result, caster.getX(), caster.getY(), maxTargets);
    }

    public List<MapEntityBase> selectInLineRect(
            MapWorldEngine scene,
            MapEntityBase caster,
            double dirX,
            double dirY,
            int length,
            int halfWidth,
            int faction,
            int maxTargets
    ) {
        double[] dir = normalizeDirection(caster.getX(), caster.getY(), dirX, dirY);
        double midX = caster.getX() + dir[0] * (length * 0.5);
        double midY = caster.getY() + dir[1] * (length * 0.5);
        int queryRadius = (int) Math.ceil(Math.hypot(length * 0.5, halfWidth)) + 32;
        List<MapEntityBase> result = new ArrayList<>();
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(midX, midY, queryRadius)) {
            if (!isEligible(scene, caster, candidate, faction)) {
                continue;
            }
            double dx = candidate.getX() - caster.getX();
            double dy = candidate.getY() - caster.getY();
            double proj = dx * dir[0] + dy * dir[1];
            if (proj < -16.0 || proj > length) {
                continue;
            }
            double perp = Math.abs(dx * (-dir[1]) + dy * dir[0]);
            if (perp <= halfWidth) {
                result.add(candidate);
            }
        }
        return sortAndCap(result, caster.getX(), caster.getY(), maxTargets);
    }

    public List<MapEntityBase> selectInRing(
            MapWorldEngine scene,
            MapEntityBase caster,
            double centerX,
            double centerY,
            int innerRadius,
            int outerRadius,
            int faction,
            int maxTargets
    ) {
        double inner2 = (double) innerRadius * innerRadius;
        double outer2 = (double) outerRadius * outerRadius;
        List<MapEntityBase> result = new ArrayList<>();
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(centerX, centerY, outerRadius + 32)) {
            if (!isEligible(scene, caster, candidate, faction)) {
                continue;
            }
            double dx = candidate.getX() - centerX;
            double dy = candidate.getY() - centerY;
            double d2 = dx * dx + dy * dy;
            if (d2 >= inner2 && d2 <= outer2) {
                result.add(candidate);
            }
        }
        return sortAndCap(result, centerX, centerY, maxTargets);
    }

    public List<MapEntityBase> selectChain(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase firstTarget,
            int bounceRadius,
            int faction,
            int maxCount
    ) {
        if (firstTarget == null || !isEligible(scene, caster, firstTarget, faction)) {
            return List.of();
        }
        List<MapEntityBase> result = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();
        MapEntityBase current = firstTarget;
        while (current != null && result.size() < maxCount) {
            result.add(current);
            visited.add(current.getEntityId());
            MapEntityBase next = null;
            double bestDist = Double.MAX_VALUE;
            for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(current.getX(), current.getY(), bounceRadius + 32)) {
                if (visited.contains(candidate.getEntityId()) || !isEligible(scene, caster, candidate, faction)) {
                    continue;
                }
                double d = MapWorldEngine.dist(current.getX(), current.getY(), candidate.getX(), candidate.getY());
                if (d <= bounceRadius && d < bestDist) {
                    bestDist = d;
                    next = candidate;
                }
            }
            current = next;
        }
        return result;
    }

    private boolean isEligible(MapWorldEngine scene, MapEntityBase caster, MapEntityBase candidate, int faction) {
        if (candidate == null || candidate.isDead() || candidate.getType() == MapEntityType.EntityDropItem) {
            return false;
        }
        return matchesFaction(scene, caster, candidate, faction);
    }

    private boolean matchesFaction(MapWorldEngine scene, MapEntityBase caster, MapEntityBase candidate, int faction) {
        return switch (faction) {
            case 1 -> {
                if (!scene.getModCombat().isHostile(caster, candidate)) {
                    yield false;
                }
                yield candidate.getType() != MapEntityType.EntityPlayer
                        || !scene.getModCombat().isPkBlockedBySafeZone(caster, candidate);
            }
            case 2 -> scene.getModCombat().isFriendly(caster, candidate);
            case 3 -> candidate != caster && scene.getModCombat().isFriendly(caster, candidate);
            case 4 -> candidate == caster;
            default -> false;
        };
    }

    private static List<MapEntityBase> sortAndCap(List<MapEntityBase> list, double refX, double refY, int maxTargets) {
        if (list.size() > 1) {
            list.sort(Comparator.comparingDouble(e -> MapWorldEngine.dist(refX, refY, e.getX(), e.getY())));
        }
        if (list.size() > maxTargets) {
            return new ArrayList<>(list.subList(0, maxTargets));
        }
        return list;
    }

    private static double[] normalizeDirection(double fromX, double fromY, double toX, double toY) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double len = Math.hypot(dx, dy);
        if (len < 1e-3) {
            return new double[]{1.0, 0.0};
        }
        return new double[]{dx / len, dy / len};
    }

    private static int getParam(List<Integer> params, int index, int defaultValue) {
        if (params == null || index >= params.size()) {
            return defaultValue;
        }
        return params.get(index);
    }
}
