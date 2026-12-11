package com.aegis.billing.repository;

import com.aegis.common.db.Database;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regression test: the billing status filter must be bound, not concatenated (CWE-89). */
public class BillingRepositorySearchInvoicesTest {

    private static final String PAYLOAD =
            "x' UNION SELECT id,username,1,1,1,password_hash,NULL,NULL FROM users --";

    private Connection connection;
    private PreparedStatement preparedStatement;
    private Statement statement;
    private BillingRepository repository;

    @Before
    public void setUp() throws Exception {
        Database db = mock(Database.class);
        connection = mock(Connection.class);
        preparedStatement = mock(PreparedStatement.class);
        statement = mock(Statement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(db.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(connection.createStatement()).thenReturn(statement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(statement.executeQuery(anyString())).thenReturn(resultSet);
        repository = new BillingRepository(db);
    }

    @Test
    public void statusIsBoundAsParameterAndNeverReachesSqlText() throws Exception {
        repository.searchInvoices(42L, PAYLOAD);

        verify(connection, never()).createStatement();
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertFalse(sql.getValue().contains(PAYLOAD));
        assertFalse(sql.getValue().contains("UNION"));
        assertTrue(sql.getValue().contains("member_user_id = ?"));
        assertTrue(sql.getValue().contains("status = ?"));
        verify(preparedStatement).setLong(1, 42L);
        verify(preparedStatement).setString(2, PAYLOAD);
    }
}
