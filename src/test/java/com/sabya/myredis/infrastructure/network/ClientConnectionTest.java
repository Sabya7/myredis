package com.sabya.myredis.infrastructure.network;

import com.sabya.myredis.domain.keyspace.Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClientConnectionTest {

    private Database database;
    private ClientConnection client;

    @BeforeEach
    void setUp() {
        database = new Database();
        client = new ClientConnection(database);
    }

    @Test
    void getCurrentDatabase_returnsInitial() {
        assertSame(database, client.getCurrentDatabase());
    }

    @Test
    void setCurrentDatabase_updatesSelection() {
        Database other = new Database();
        client.setCurrentDatabase(other);
        assertSame(other, client.getCurrentDatabase());
    }

    @Test
    void isAuthenticated_defaultFalse() {
        assertFalse(client.isAuthenticated());
    }

    @Test
    void setAuthenticated_updatesState() {
        client.setAuthenticated(true);
        assertTrue(client.isAuthenticated());
        client.setAuthenticated(false);
        assertFalse(client.isAuthenticated());
    }
}
