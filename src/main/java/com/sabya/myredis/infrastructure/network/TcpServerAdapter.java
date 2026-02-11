package com.sabya.myredis.infrastructure.network;

import com.sabya.myredis.config.RedisConfig;
import com.sabya.myredis.infrastructure.protocol.RespParser;
import com.sabya.myredis.infrastructure.protocol.RespSerializer;
import io.netty.channel.ChannelOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpServer;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class TcpServerAdapter {

    private static final Logger log = LoggerFactory.getLogger(TcpServerAdapter.class);

    private final RedisConfig config;
    private final RespParser parser;
    private final RespSerializer serializer;
    private DisposableServer server;

    public TcpServerAdapter(RedisConfig config, RespParser parser, RespSerializer serializer) {
        this.config = config;
        this.parser = parser;
        this.serializer = serializer;
    }

    @PostConstruct
    public void start() {
        String host = config.getServer().getHost();
        int port = config.getServer().getPort();

        server = TcpServer.create()
                .host(host)
                .port(port)
                .option(ChannelOption.SO_BACKLOG, config.getServer().getTcpBacklog())
                .handle((inbound, outbound) -> {
                    StringBuilder buffer = new StringBuilder();
                    return inbound.receive()
                            .asString(StandardCharsets.UTF_8)
                            .concatMap(chunk -> {
                                buffer.append(chunk);
                                List<String> responses = new ArrayList<>();
                                while (true) {
                                    var opt = parser.tryParseWithConsumed(buffer.toString());
                                    if (opt.isEmpty()) break;
                                    RespParser.RespParseResult r = opt.get();
                                    responses.add(serializer.serialize(r.value()));
                                    buffer.delete(0, r.consumed());
                                }
                                if (responses.isEmpty()) return Mono.<Void>empty();
                                return Flux.fromIterable(responses)
                                        .concatMap(s -> outbound.sendString(Mono.just(s)).then());
                            })
                            .then(Mono.never());
                })
                .bindNow();

        log.info("myredis server started on port {}", port);
    }

    /** Returns the actual port the server is bound to (useful when config port is 0). */
    public int getPort() {
        if (server == null) return 0;
        var address = server.address();
        return address instanceof java.net.InetSocketAddress inet ? inet.getPort() : 0;
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.disposeNow();
            log.info("myredis server stopped");
        }
    }
}
