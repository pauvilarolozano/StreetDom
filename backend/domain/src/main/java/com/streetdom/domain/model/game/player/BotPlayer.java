package com.streetdom.domain.model.game.player;

import java.time.Instant;
import java.util.UUID;

public class BotPlayer extends  Player {

    public BotPlayer(UUID id, UUID gameId, PlayerRole role, Instant joinedAt) {
        super(id,gameId,role,joinedAt);
    }

    public static BotPlayer create(UUID gameId, Instant now) {
        return new BotPlayer(
                UUID.randomUUID(),
                gameId,
                PlayerRole.UNASSIGNED,
                now
        );
    }

    @Override
    public PlayerType getType() {
        return PlayerType.BOT;
    }
}
