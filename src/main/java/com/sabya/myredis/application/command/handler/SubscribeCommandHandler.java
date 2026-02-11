package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.SubscribeCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.pubsub.ChannelManager;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class SubscribeCommandHandler implements CommandHandler<SubscribeCommand> {

    private final ChannelManager channelManager;

    public SubscribeCommandHandler(ChannelManager channelManager) {
        this.channelManager = channelManager;
    }

    @Override
    public String getCommandName() {
        return "SUBSCRIBE";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        if (client == null) throw new IllegalStateException("SUBSCRIBE requires client");
        SubscribeCommand cmd = (SubscribeCommand) command;
        for (String channel : cmd.getChannels()) {
            channelManager.subscribe(client, channel);
        }
        return "OK";
    }
}
