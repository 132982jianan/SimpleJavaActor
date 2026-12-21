package game.robot.scenario;

import game.proto.ErrorCode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/*
 功能：线程安全的传奇 MMO 压测指标聚合与格式化报表输出器（在线数、登录/施法延迟分位数、移动/技能/聊天与错误分布）。
 */
public final class StressMetricsReporter {
    private final AtomicInteger connectedCount = new AtomicInteger(0);
    private final AtomicInteger loggedInCount = new AtomicInteger(0);
    private final AtomicInteger inMapCount = new AtomicInteger(0);
    private final AtomicLong connectFailures = new AtomicLong(0L);
    private final AtomicLong movesSent = new AtomicLong(0L);
    private final AtomicLong skillsSent = new AtomicLong(0L);
    private final AtomicLong chatsSent = new AtomicLong(0L);
    private final AtomicLong reconnectsCompleted = new AtomicLong(0L);
    private final ConcurrentLinkedQueue<Long> loginLatenciesMs = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Long> skillLatenciesMs = new ConcurrentLinkedQueue<>();
    private final Map<Integer, AtomicLong> errorCode2CountMap = new ConcurrentHashMap<>();

    public void onConnected() {
        connectedCount.incrementAndGet();
    }

    public void onDisconnected(boolean wasLoggedIn, boolean wasInMap) {
        connectedCount.decrementAndGet();
        if (wasLoggedIn) {
            loggedInCount.decrementAndGet();
        }
        if (wasInMap) {
            inMapCount.decrementAndGet();
        }
    }

    public void onConnectFailure() {
        connectFailures.incrementAndGet();
    }

    public void onLoginSuccess(long latencyMs) {
        loggedInCount.incrementAndGet();
        loginLatenciesMs.add(Math.max(0L, latencyMs));
    }

    public void onEnterMap() {
        inMapCount.incrementAndGet();
    }

    public void onMoveSent() {
        movesSent.incrementAndGet();
    }

    public void onSkillSent() {
        skillsSent.incrementAndGet();
    }

    public void onSkillAck(long latencyMs) {
        skillLatenciesMs.add(Math.max(0L, latencyMs));
    }

    public void onChatSent() {
        chatsSent.incrementAndGet();
    }

    public void onReconnectCompleted() {
        reconnectsCompleted.incrementAndGet();
    }

    public void recordError(ErrorCode code) {
        if (code == null || code == ErrorCode.ErrOk) {
            return;
        }
        errorCode2CountMap.computeIfAbsent(code.getNumber(), ignored -> new AtomicLong(0L)).incrementAndGet();
    }

    /*
     功能：生成当前时间片的结构化压测统计摘要字符串。
     */
    public String formatSummary(String tag) {
        List<Long> sortedLogins = new ArrayList<>(loginLatenciesMs);
        Collections.sort(sortedLogins);
        List<Long> sortedSkills = new ArrayList<>(skillLatenciesMs);
        Collections.sort(sortedSkills);

        String errorSummary;
        if (errorCode2CountMap.isEmpty()) {
            errorSummary = "无";
        } else {
            List<Map.Entry<Integer, AtomicLong>> entries = new ArrayList<>(errorCode2CountMap.entrySet());
            entries.sort(Comparator.comparingInt(Map.Entry::getKey));
            StringBuilder errBuilder = new StringBuilder();
            for (int i = 0; i < entries.size(); i++) {
                if (i > 0) {
                    errBuilder.append(", ");
                }
                int codeNum = entries.get(i).getKey();
                ErrorCode resolved = ErrorCode.forNumber(codeNum);
                String name = resolved != null ? resolved.name() : "Code#" + codeNum;
                errBuilder.append(name).append('=').append(entries.get(i).getValue().get());
            }
            errorSummary = errBuilder.toString();
        }

        return "[" + tag + "] "
                + "在线=" + connectedCount.get()
                + ", 已登角=" + loggedInCount.get()
                + ", 在图=" + inMapCount.get()
                + ", 连接失败=" + connectFailures.get()
                + ", 登录耗时(ms) P50=" + percentile(sortedLogins, 0.50)
                + "/P95=" + percentile(sortedLogins, 0.95)
                + "/P99=" + percentile(sortedLogins, 0.99)
                + ", 施法耗时(ms) P50=" + percentile(sortedSkills, 0.50)
                + "/P99=" + percentile(sortedSkills, 0.99)
                + ", 移动=" + movesSent.get()
                + ", 施法=" + skillsSent.get()
                + ", 聊天=" + chatsSent.get()
                + ", 重连=" + reconnectsCompleted.get()
                + ", 错误分布=[" + errorSummary + "]";
    }

    private static long percentile(List<Long> sorted, double ratio) {
        if (sorted.isEmpty()) {
            return 0L;
        }
        int idx = (int) Math.round((sorted.size() - 1) * ratio);
        int bounded = Math.max(0, Math.min(idx, sorted.size() - 1));
        return sorted.get(bounded);
    }
}
