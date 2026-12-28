package com.diy.framework.transaction.interceptor;

import com.diy.framework.transaction.PlatformTransactionManager;
import com.diy.framework.transaction.TransactionStatus;
import java.lang.reflect.Method;
import net.sf.cglib.proxy.MethodInterceptor;
import net.sf.cglib.proxy.MethodProxy;

public class TransactionInterceptor implements MethodInterceptor {
    private final Object target;
    private final PlatformTransactionManager transactionManager;

    public TransactionInterceptor(Object target, PlatformTransactionManager transactionManager) {
        this.target = target;
        this.transactionManager = transactionManager;
    }

    @Override
    public Object intercept(Object obj, Method method, Object[] args, MethodProxy methodProxy) throws Throwable {
        TransactionStatus status = transactionManager.getTransaction();
        Object result;
        try {
            result = methodProxy.invoke(target, args);
        } catch (Throwable ex) {
            completeTransactionAfterThrowing(ex, status);
            throw ex;
        }
        transactionManager.commit(status);
        return result;
    }

    private void completeTransactionAfterThrowing(Throwable ex, TransactionStatus status) {
        if (ex instanceof RuntimeException || ex instanceof Error) {
            transactionManager.rollback(status);
        } else {
            transactionManager.commit(status);
        }
    }
}
