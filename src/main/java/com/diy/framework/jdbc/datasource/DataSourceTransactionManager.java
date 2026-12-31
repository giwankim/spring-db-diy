package com.diy.framework.jdbc.datasource;

import com.diy.framework.transaction.PlatformTransactionManager;
import com.diy.framework.transaction.TransactionException;
import com.diy.framework.transaction.TransactionStatus;
import com.diy.framework.transaction.support.TransactionSynchronizationManager;
import java.sql.Connection;
import java.sql.SQLException;

public class DataSourceTransactionManager implements PlatformTransactionManager {
    private final DataSource dataSource;

    public DataSourceTransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public TransactionStatus getTransaction() {
        ConnectionHolder existing = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
        if (existing != null) {
            return new DataSourceTransactionStatus(existing, false);
        }
        return startTransaction();
    }

    private TransactionStatus startTransaction() {
        Connection con;
        try {
            con = dataSource.getConnection();
        } catch (SQLException e) {
            throw new TransactionException("Could not open JDBC Connection for transaction", e);
        }
        try {
            con.setAutoCommit(false);
        } catch (SQLException e) {
            DataSourceUtils.releaseConnection(con, dataSource);
            throw new TransactionException("Could not begin JDBC transaction", e);
        }
        ConnectionHolder conHolder = new ConnectionHolder(con);
        TransactionSynchronizationManager.bindResource(dataSource, conHolder);
        return new DataSourceTransactionStatus(conHolder, true);
    }

    @Override
    public void commit(TransactionStatus status) {
        DataSourceTransactionStatus txStatus = (DataSourceTransactionStatus) status;

        if (!txStatus.newTransaction()) {
            return;
        }

        if (txStatus.connectionHolder().isRollbackOnly()) {
            rollback(status);
            throw new TransactionException("Transaction rolled back because it has been marked as rollback-only");
        }

        Connection con = txStatus.connectionHolder().getConnection();
        try {
            con.commit();
        } catch (SQLException e) {
            throw new TransactionException("Could not commit JDBC transaction", e);
        } finally {
            cleanup(con);
        }
    }

    @Override
    public void rollback(TransactionStatus status) {
        DataSourceTransactionStatus txStatus = (DataSourceTransactionStatus) status;

        if (!txStatus.newTransaction()) {
            txStatus.connectionHolder().setRollbackOnly();
            return;
        }

        Connection con = txStatus.connectionHolder().getConnection();
        try {
            con.rollback();
        } catch (SQLException e) {
            throw new TransactionException("Could not roll back JDBC transaction", e);
        } finally {
            cleanup(con);
        }
    }

    private void cleanup(Connection con) {
        TransactionSynchronizationManager.unbindResource(dataSource);
        try {
            con.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
        DataSourceUtils.releaseConnection(con, dataSource);
    }

    private record DataSourceTransactionStatus(ConnectionHolder connectionHolder, boolean newTransaction)
            implements TransactionStatus {}
}
