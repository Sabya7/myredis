package com.sabya.myredis.domain.keyspace;

import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeyspaceManagerTest {

    private KeyspaceManager manager;

    @BeforeEach
    void setUp() {
        manager = new KeyspaceManager();
    }

    @Test
    void getDatabase_returnsSameInstancePerIndex() {
        Database db0 = manager.getDatabase(0);
        Database db1 = manager.getDatabase(1);
        assertNotNull(db0);
        assertNotNull(db1);
        assertNotSame(db0, db1);
        assertSame(db0, manager.getDatabase(0));
    }

    @Test
    void getDatabase_indices0To15_valid() {
        for (int i = 0; i < 16; i++) {
            assertNotNull(manager.getDatabase(i));
        }
    }

    @Test
    void getDatabase_indexOutOfRange_throws() {
        assertThrows(IllegalArgumentException.class, () -> manager.getDatabase(-1));
        assertThrows(IllegalArgumentException.class, () -> manager.getDatabase(16));
    }

    @Test
    void selectDatabase_clientRemembersSelectedDatabase() {
        Database db0 = manager.getDatabase(0);
        Database db2 = manager.getDatabase(2);
        ClientConnection client = new ClientConnection(db0);

        assertSame(db0, client.getCurrentDatabase());

        manager.selectDatabase(client, 2);
        assertSame(db2, client.getCurrentDatabase());

        manager.selectDatabase(client, 0);
        assertSame(db0, client.getCurrentDatabase());
    }

    @Test
    void selectDatabase_invalidIndex_throws() {
        ClientConnection client = new ClientConnection(manager.getDatabase(0));
        assertThrows(IllegalArgumentException.class, () -> manager.selectDatabase(client, 16));
    }

    @Test
    void getDatabaseCount_returns16() {
        assertEquals(16, manager.getDatabaseCount());
    }

    @Test
    void customDatabaseCount_usesProvidedSize() {
        KeyspaceManager custom = new KeyspaceManager(4);
        assertEquals(4, custom.getDatabaseCount());
        for (int i = 0; i < 4; i++) {
            assertNotNull(custom.getDatabase(i));
        }
        assertThrows(IllegalArgumentException.class, () -> custom.getDatabase(4));
    }
}
