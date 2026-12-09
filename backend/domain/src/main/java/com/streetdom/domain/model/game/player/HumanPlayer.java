package com.streetdom.domain.model.game.player;

import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public class HumanPlayer extends Player{

    private final UUID userId;

    public HumanPlayer(UUID id, UUID gameId, PlayerRole role, Instant joinedAt, UUID userId) {
        super(id,gameId,role,joinedAt);
        this.userId = Objects.requireNonNull(userId);
    }

    public static HumanPlayer create(UUID gameId, Instant now, UUID userId) {
        return new HumanPlayer(
                UUID.randomUUID(),
                gameId,
                PlayerRole.UNASSIGNED,
                now,
                userId
        );
    }

    @Override
    public PlayerType getType() {
        return PlayerType.HUMAN;
    }
}
