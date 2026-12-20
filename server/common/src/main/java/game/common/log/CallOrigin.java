package game.common.log;

import game.common.actor.ActorIdBase;
import game.common.context.NodeContext;
import java.util.function.Supplier;

/*
 功能：维护并推断当前调用来源（如 game1.PlayerActor(10001)、center1.CenterStart.start），供 RPC 与 Actor 流向日志使用。
 */
public final class CallOrigin {
    private static final ThreadLocal<CallOriginSnapshot> threadOriginSnapshot = new ThreadLocal<>();
    private static final StackWalker stackWalker = StackWalker.getInstance();

    private CallOrigin() {
    }

    public static CallOriginSnapshot currentSnapshot() {
        return threadOriginSnapshot.get();
    }

    public static void setThreadSnapshot(CallOriginSnapshot snapshot) {
        if (snapshot == null) {
            threadOriginSnapshot.remove();
        } else {
            threadOriginSnapshot.set(snapshot);
        }
    }

    public static String currentNodeName() {
        if (NodeContext.isIdentityInitialized()) {
            return NodeContext.getProcessName();
        }
        return "-";
    }

    public static String currentOrInfer() {
        CallOriginSnapshot snapshot = threadOriginSnapshot.get();
        if (snapshot != null && snapshot.origin() != null && !snapshot.origin().isBlank()) {
            return snapshot.origin();
        }
        return inferFromStack();
    }

    public static String currentRpcServicePrefix() {
        CallOriginSnapshot snapshot = threadOriginSnapshot.get();
        return snapshot != null ? snapshot.rpcServicePrefix() : null;
    }

    public static <R> R withSnapshot(CallOriginSnapshot snapshot, Supplier<R> action) {
        CallOriginSnapshot previous = currentSnapshot();
        setThreadSnapshot(snapshot);
        try {
            return action.get();
        } finally {
            setThreadSnapshot(previous);
        }
    }

    public static void runWithSnapshot(CallOriginSnapshot snapshot, Runnable action) {
        CallOriginSnapshot previous = currentSnapshot();
        setThreadSnapshot(snapshot);
        try {
            action.run();
        } finally {
            setThreadSnapshot(previous);
        }
    }

    public static <R> R withComponentOrigin(String componentMethod, Supplier<R> action) {
        return withSnapshot(new CallOriginSnapshot(formatComponent(componentMethod)), action);
    }

    public static void runWithComponentOrigin(String componentMethod, Runnable action) {
        runWithSnapshot(new CallOriginSnapshot(formatComponent(componentMethod)), action);
    }

    public static String formatComponent(String componentName) {
        String nodeName = currentNodeName();
        if ("-".equals(nodeName)) {
            return componentName;
        }
        return nodeName + "." + componentName;
    }

    public static String formatActor(ActorIdBase actorId) {
        String actorLabel = formatActorLabel(actorId.toString());
        String nodeName = currentNodeName();
        if ("-".equals(nodeName)) {
            return actorLabel;
        }
        return nodeName + "." + actorLabel;
    }

    public static String formatActorLabel(String rawActorIdText) {
        int bracketIndex = rawActorIdText.indexOf('[');
        int parenIndex = rawActorIdText.indexOf('(');
        int openIndex;
        char closeChar;
        if (parenIndex >= 0 && (bracketIndex < 0 || parenIndex < bracketIndex)) {
            openIndex = parenIndex;
            closeChar = ')';
        } else if (bracketIndex >= 0) {
            openIndex = bracketIndex;
            closeChar = ']';
        } else {
            return stripIdSuffix(rawActorIdText);
        }

        String typePrefix = stripIdSuffix(rawActorIdText.substring(0, openIndex));
        int closeIndex = rawActorIdText.lastIndexOf(closeChar);
        if (closeIndex <= openIndex) {
            return typePrefix;
        }
        String innerArgs = rawActorIdText.substring(openIndex + 1, closeIndex);
        if (!innerArgs.contains(",")) {
            int equalIndex = innerArgs.indexOf('=');
            if (equalIndex >= 0) {
                String singleValue = innerArgs.substring(equalIndex + 1);
                return typePrefix + "(" + singleValue + ")";
            }
        }
        return typePrefix + "(" + innerArgs + ")";
    }

    private static String stripIdSuffix(String rawName) {
        if (rawName.endsWith("Id")) {
            return rawName.substring(0, rawName.length() - 2);
        }
        return rawName;
    }

    private static String inferFromStack() {
        String inferredFrame = stackWalker.walk(stream -> stream
                .filter(frame -> isBusinessFrame(frame.getClassName()))
                .findFirst()
                .map(frame -> formatStackFrame(frame.getClassName(), frame.getMethodName()))
                .orElse(null));
        if (inferredFrame == null) {
            return currentNodeName();
        }
        return formatComponent(inferredFrame);
    }

    private static boolean isBusinessFrame(String className) {
        if (!className.startsWith("game.")) {
            return false;
        }
        if (className.startsWith("game.common.log.")
                || className.startsWith("game.common.actor.")
                || className.startsWith("game.common.rpc.")
                || className.startsWith("game.common.service.")) {
            return false;
        }
        return true;
    }

    private static String formatStackFrame(String className, String methodName) {
        int lastDot = className.lastIndexOf('.');
        String simpleName = lastDot >= 0 ? className.substring(lastDot + 1) : className;
        int dollarIndex = simpleName.indexOf('$');
        if (dollarIndex >= 0) {
            simpleName = simpleName.substring(0, dollarIndex);
        }
        if ("run".equals(methodName) || "call".equals(methodName) || methodName.contains("$")) {
            return simpleName;
        }
        return simpleName + "." + methodName;
    }
}
