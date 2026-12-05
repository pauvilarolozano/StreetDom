package com.streetdom.domain.model.game.player;

import lombok.Getter;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public abstract class Player {
    private final UUID id;
    private final UUID gameId;
    private PlayerRole role;
    private final Instant joinedAt;

    protected Player(UUID id, UUID gameId, PlayerRole role, Instant joinedAt) {
        this.id = Objects.requireNonNull(id);
        this.gameId = Objects.requireNonNull(gameId);
        this.role = Objects.requireNonNull(role);
        this.joinedAt = Objects.requireNonNull(joinedAt);
    }

    public abstract PlayerType getType();

    public void assignRole(PlayerRole role) {
        this.role = Objects.requireNonNull(role);
    }
}


