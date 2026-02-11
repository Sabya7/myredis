package com.sabya.myredis.domain.pubsub;

import com.sabya.myredis.infrastructure.network.ClientConnection;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks channel subscriptions: channel name -> set of subscribed clients. */
@Component
public class ChannelManager {

    private final ConcurrentHashMap<String, Set<ClientConnection>> channelToClients = new ConcurrentHashMap<>();

    public void subscribe(ClientConnection client, String channel) {
        channelToClients.computeIfAbsent(channel, k -> ConcurrentHashMap.newKeySet()).add(client);
    }

    public void unsubscribe(ClientConnection client, String channel) {
        Set<ClientConnection> set = channelToClients.get(channel);
        if (set != null) set.remove(client);
    }

    public Set<ClientConnection> getSubscribers(String channel) {
        return Set.copyOf(channelToClients.getOrDefault(channel, Set.of()));
    }

    public int publish(String channel, String message) {
        Set<ClientConnection> subs = channelToClients.get(channel);
        return subs == null ? 0 : subs.size();
    }
}
