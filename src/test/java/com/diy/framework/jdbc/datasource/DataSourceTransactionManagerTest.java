package com.diy.framework.jdbc.datasource;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.diy.framework.transaction.PlatformTransactionManager;
import com.diy.framework.transaction.TransactionException;
import com.diy.framework.transaction.TransactionStatus;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class DataSourceTransactionManagerTest {
    private final Connection con = mock(Connection.class);
    private final PlatformTransactionManager transactionManager = new DataSourceTransactionManager(() -> con);

    @Test
    void outerCommitRollsBackWhenInnerRolledBack() throws SQLException {
        TransactionStatus outer = transactionManager.getTransaction();
        TransactionStatus inner = transactionManager.getTransaction();

        transactionManager.rollback(inner);
        verify(con, never()).rollback();

        assertThatExceptionOfType(TransactionException.class).isThrownBy(() -> transactionManager.commit(outer));
        verify(con).rollback();
        verify(con, never()).commit();
        verify(con).close();
    }
}
