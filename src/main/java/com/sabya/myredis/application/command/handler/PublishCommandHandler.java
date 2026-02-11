package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.CommandHandler;
import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.application.command.command.PublishCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.pubsub.ChannelManager;
import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class PublishCommandHandler implements CommandHandler<PublishCommand> {

    private final ChannelManager channelManager;

    public PublishCommandHandler(ChannelManager channelManager) {
        this.channelManager = channelManager;
    }

    @Override
    public String getCommandName() {
        return "PUBLISH";
    }

    @Override
    public Object handle(Command command, Database database, ClientConnection client) {
        PublishCommand cmd = (PublishCommand) command;
        String channel = cmd.getChannel();
        String message = cmd.getMessage();
        if (channel == null || message == null) throw new IllegalArgumentException("PUBLISH requires channel message");
        int count = channelManager.publish(channel, message);
        return (long) count;
    }
}
