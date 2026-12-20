package game.common.modules.config.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/*
 功能：声明 Luban 配置模块加载顺序（order 越小越先加载，默认 Integer.MAX_VALUE）。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ConfigModule {
    int order() default Integer.MAX_VALUE;
}
