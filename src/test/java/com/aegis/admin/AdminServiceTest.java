package com.aegis.admin;

import com.aegis.admin.service.AdminService;
import com.aegis.common.db.Database;
import org.junit.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Regression test: the admin user listing must never expose password hashes. */
public class AdminServiceTest {

    @Test
    public void listAllUsersDoesNotExposePasswordHashes() throws Exception {
        Database db = mock(Database.class);
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        ResultSet rs = mock(ResultSet.class);
        when(db.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.executeQuery(anyString())).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getLong("id")).thenReturn(1L);
        when(rs.getString("username")).thenReturn("someuser");
        when(rs.getString("full_name")).thenReturn("Some User");
        when(rs.getString("email")).thenReturn("someuser@example.test");
        when(rs.getString("role")).thenReturn("MEMBER");
        when(rs.getString("password_hash")).thenReturn("not-a-real-hash");

        List<Map<String, Object>> users = new AdminService(db).listAllUsers();

        assertEquals(1, users.size());
        assertEquals("someuser", users.get(0).get("username"));
        assertFalse(users.get(0).containsKey("passwordHash"));
        assertFalse(users.get(0).containsValue("not-a-real-hash"));
    }
}
