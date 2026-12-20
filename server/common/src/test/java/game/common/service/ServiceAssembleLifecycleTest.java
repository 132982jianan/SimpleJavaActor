package game.common.service;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/*
 功能：验证 SingletonFactory.registerAndInit 先全量登记再依次调用 onInit()，天然支持组件间循环依赖装配。
 */
class ServiceAssembleLifecycleTest {
    @AfterEach
    void tearDown() {
        SingletonFactory.clear();
    }

    @Test
    void registerAndInitResolvesCircularDependenciesCleanly() {
        List<String> events = new ArrayList<>();
        ServiceAlpha alpha = new ServiceAlpha(events);
        ServiceBeta beta = new ServiceBeta(events);

        SingletonFactory.registerAndInit(List.of(alpha, beta));

        assertSame(beta, alpha.beta);
        assertSame(alpha, beta.alpha);
        assertEquals("beta:ping", alpha.callBeta());
        assertEquals("alpha:pong", beta.callAlpha());
        assertEquals(List.of("alpha:init", "beta:init"), events);
    }

    private static final class ServiceAlpha implements IService {
        private final List<String> events;
        private ServiceBeta beta;

        private ServiceAlpha(List<String> events) {
            this.events = events;
        }

        @Override
        public void onInit() {
            this.beta = SingletonFactory.getInst(ServiceBeta.class);
            events.add("alpha:init");
        }

        private String callBeta() {
            return beta.ping();
        }

        private String pong() {
            return "alpha:pong";
        }
    }

    private static final class ServiceBeta implements IService {
        private final List<String> events;
        private ServiceAlpha alpha;

        private ServiceBeta(List<String> events) {
            this.events = events;
        }

        @Override
        public void onInit() {
            this.alpha = SingletonFactory.getInst(ServiceAlpha.class);
            events.add("beta:init");
        }

        private String callAlpha() {
            return alpha.pong();
        }

        private String ping() {
            return "beta:ping";
        }
    }
}
