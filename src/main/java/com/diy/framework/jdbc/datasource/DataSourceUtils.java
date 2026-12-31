package com.diy.framework.jdbc.datasource;

import com.diy.framework.dao.DataAccessException;
import com.diy.framework.transaction.support.TransactionSynchronizationManager;
import java.sql.Connection;
import java.sql.SQLException;

public abstract class DataSourceUtils {
    public static Connection getConnection(DataSource dataSource) {
        ConnectionHolder conHolder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
        if (conHolder != null) {
            return conHolder.getConnection();
        }
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to obtain JDBC Connection", e);
        }
    }

    public static void releaseConnection(Connection con, DataSource dataSource) {
        ConnectionHolder conHolder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
        if (conHolder != null && conHolder.getConnection() == con) {
            return;
        }
        try {
            con.close();
        } catch (SQLException ignored) {
        }
    }
}
