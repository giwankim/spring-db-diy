package com.diy.framework.jdbc.datasource;

import java.sql.Connection;

public class ConnectionHolder {
    private final Connection connection;
    private boolean rollbackOnly = false;

    public ConnectionHolder(Connection connection) {
        this.connection = connection;
    }

    public Connection getConnection() {
        return connection;
    }

    public void setRollbackOnly() {
        rollbackOnly = true;
    }

    public boolean isRollbackOnly() {
        return rollbackOnly;
    }
}
