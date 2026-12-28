package com.diy.learningtest.cglib;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.sf.cglib.proxy.Callback;
import net.sf.cglib.proxy.Enhancer;
import net.sf.cglib.proxy.MethodInterceptor;
import net.sf.cglib.proxy.NoOp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CglibTest {
    List<String> events;

    @BeforeEach
    void setUp() {
        events = new ArrayList<>();
    }

    @Test
    @DisplayName("1 - Greeter 프록시 생성")
    void createProxy() {
        Greeter proxy = createGreeterProxy(NoOp.INSTANCE);

        assertThat(proxy).isNotNull();
        assertThat(proxy.getClass()).isNotEqualTo(Greeter.class);
        assertThat(proxy.getClass().getSuperclass()).isEqualTo(Greeter.class);
        System.out.println(proxy.getClass().getName());
        System.out.println(proxy.getClass().getSuperclass());
    }

    @Test
    @DisplayName("2 - 메서드 호출 앞뒤에 로그 출력")
    void interceptMethod() {
        Greeter proxy = createGreeterProxy((obj, method, args, methodProxy) -> {
            System.out.println("[before] " + method.getName());
            events.add("before");

            Object result = methodProxy.invokeSuper(obj, args);

            System.out.println("[after] " + method.getName());
            events.add("after");
            return result;
        });

        String greeting = proxy.hello("world");

        assertThat(greeting).isEqualTo("anonymous: hello, world");
        assertThat(events).containsExactly("before", "after");
    }

    @Test
    @DisplayName("3 - 정상 종료면 commit, 예외면 rollback 출력")
    void commitOrRollback() {
        Greeter proxy = createGreeterProxy((obj, method, args, methodProxy) -> {
            Object result;
            try {
                result = methodProxy.invokeSuper(obj, args);
            } catch (Throwable e) {
                System.out.println("[rollback] " + method.getName());
                events.add("rollback");
                throw e;
            }
            System.out.println("[commit] " + method.getName());
            events.add("commit");
            return result;
        });

        assertThatThrownBy(proxy::fail)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("실패");
        assertThat(events).containsExactly("rollback");

        events.clear();
        assertThat(proxy.hello("world")).isEqualTo("anonymous: hello, world");
        assertThat(events).containsExactly("commit");
    }

    @Test
    @DisplayName("4 - 인자를 가진 생성자로 프록시 생성")
    void createWithArgs() {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(Greeter.class);
        enhancer.setCallback(NoOp.INSTANCE);

        System.out.println("1. before create");
        Greeter proxy = (Greeter) enhancer.create(new Class[] {String.class}, new Object[] {"proxy"});
        System.out.println("2. after create");

        assertThat(proxy.hello("world")).isEqualTo("proxy: hello, world");
    }

    @Test
    @DisplayName("5-1 - invokeSuper 는 내부 호출도 가로챈다")
    void invokeSuperInterceptsInnerCalls() {
        AtomicInteger counter = new AtomicInteger();
        Greeter proxy = createGreeterProxy((obj, method, args, methodProxy) -> {
            counter.incrementAndGet();
            events.add(method.getName());
            return methodProxy.invokeSuper(obj, args);
        });

        proxy.helloTwice("world");

        assertThat(counter.get()).isEqualTo(3);
        assertThat(events).containsExactly("helloTwice", "hello", "hello");
    }

    @Test
    @DisplayName("5-2 - invoke 는 내부 호출을 가로채지 못한다")
    void invokeMissesInnerCalls() {
        Greeter target = new Greeter();
        AtomicInteger counter = new AtomicInteger();
        Greeter proxy = createGreeterProxy((obj, method, args, methodProxy) -> {
            counter.incrementAndGet();
            events.add(method.getName());
            return methodProxy.invoke(target, args);
        });

        proxy.helloTwice("world");

        assertThat(counter.get()).isEqualTo(1);
        assertThat(events).containsExactly("helloTwice");
    }

    @Test
    @DisplayName("6-1 - final 메서드는 가로챌 수 없다")
    void cannotInterceptFinalMethod() {
        Greeter proxy = createGreeterProxy(recordCalls());

        proxy.bye();
        proxy.hello("world");

        assertThat(events).containsExactly("hello");
    }

    @Test
    @DisplayName("6-2 - final 클래스는 프록시를 만들 수 없다")
    void cannotProxyFinalClass() {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(FinalGreeter.class);
        enhancer.setCallback(NoOp.INSTANCE);

        assertThatIllegalArgumentException().isThrownBy(enhancer::create).withMessageContaining("final class");
    }

    @Test
    @DisplayName("7 - @Logging 이 붙은 메서드만 가로채기")
    void filterByAnnotation() {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(Greeter.class);
        enhancer.setCallbacks(new Callback[] {
            NoOp.INSTANCE,
            (MethodInterceptor) (obj, method, args, methodProxy) -> {
                System.out.println("[log] " + method.getName());
                events.add("log");
                return methodProxy.invokeSuper(obj, args);
            }
        });
        enhancer.setCallbackFilter(method -> method.isAnnotationPresent(Logging.class) ? 1 : 0);
        Greeter proxy = (Greeter) enhancer.create();

        proxy.hello("world"); // 로그가 1번 찍힌다

        assertThat(events).containsExactly("log");

        events.clear();
        proxy.helloTwice("world world"); // 로그가 2번 찍힌다

        assertThat(events).containsExactly("log", "log");
    }

    private static Greeter createGreeterProxy(Callback callback) {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(Greeter.class);
        enhancer.setCallback(callback);
        return (Greeter) enhancer.create();
    }

    private static Greeter createGreeterProxy(MethodInterceptor interceptor) {
        return createGreeterProxy((Callback) interceptor);
    }

    private MethodInterceptor recordCalls() {
        return (obj, method, args, methodProxy) -> {
            events.add(method.getName());
            return methodProxy.invokeSuper(obj, args);
        };
    }
}
