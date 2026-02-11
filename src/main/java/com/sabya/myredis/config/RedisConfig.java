package com.sabya.myredis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import lombok.Data;

@Configuration
@ConfigurationProperties(prefix = "myredis")
@Data
public class RedisConfig {
    
    private Server server = new Server();
    private Database database = new Database();
    private Memory memory = new Memory();
    private Persistence persistence = new Persistence();
    private Replication replication = new Replication();
    private Logging logging = new Logging();
    
    @Data
    public static class Server {
        private int port = 6379;
        private String host = "localhost";
        private int tcpBacklog = 511;
        private int timeout = 0;
    }
    
    @Data
    public static class Database {
        private int count = 16;
    }
    
    @Data
    public static class Memory {
        private long maxMemory = 0;
        private String maxMemoryPolicy = "noeviction";
        private int maxMemorySamples = 5;
    }
    
    @Data
    public static class Persistence {
        private boolean enabled = false;
        private Rdb rdb = new Rdb();
        private Aof aof = new Aof();
        
        @Data
        public static class Rdb {
            private boolean enabled = false;
            private String filename = "dump.rdb";
            private String dir = "./";
        }
        
        @Data
        public static class Aof {
            private boolean enabled = false;
            private String filename = "appendonly.aof";
            private String appendfsync = "everysec";
        }
    }
    
    @Data
    public static class Replication {
        private boolean enabled = false;
        private String role = "master";
    }
    
    @Data
    public static class Logging {
        private String level = "INFO";
    }
}
