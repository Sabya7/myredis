package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.BgrewriteaofCommand;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.keyspace.KeyspaceManager;
import com.sabya.myredis.infrastructure.persistence.AofRewriter;
import com.sabya.myredis.infrastructure.protocol.RespSerializer;
import org.springframework.stereotype.Component;

import java.nio.file.Paths;

@Component
public class BgrewriteaofCommandHandler implements CommandHandler<BgrewriteaofCommand> {

    private final KeyspaceManager keyspaceManager;
    private final RespSerializer serializer;
    private final String aofDir;
    private final String aofFilename;

    public BgrewriteaofCommandHandler(KeyspaceManager keyspaceManager, RespSerializer serializer,
                                     com.sabya.myredis.config.RedisConfig config) {
        this.keyspaceManager = keyspaceManager;
        this.serializer = serializer;
        this.aofDir = config.getPersistence().getRdb().getDir();
        this.aofFilename = config.getPersistence().getAof().getFilename();
    }

    @Override
    public String getCommandName() {
        return "BGREWRITEAOF";
    }

    @Override
    public Object handle(Command command, Database database, com.sabya.myredis.infrastructure.network.ClientConnection client) {
        try {
            var path = Paths.get(aofDir, aofFilename);
            Database[] dbs = new Database[keyspaceManager.getDatabaseCount()];
            for (int i = 0; i < dbs.length; i++) {
                dbs[i] = keyspaceManager.getDatabase(i);
            }
            new AofRewriter(path, serializer).rewrite(dbs);
            return "OK";
        } catch (Exception e) {
            throw new RuntimeException("BGREWRITEAOF failed: " + e.getMessage());
        }
    }
}
