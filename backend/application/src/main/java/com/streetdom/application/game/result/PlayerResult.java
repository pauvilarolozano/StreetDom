package com.streetdom.application.game.result;

import com.streetdom.domain.model.game.player.PlayerRole;
import com.streetdom.domain.model.game.player.PlayerType;

import java.time.Instant;
import java.util.UUID;

public record PlayerResult(
        UUID id,
        UUID gameId,
        PlayerType type,
        PlayerRole role,
        Instant joinedAt
) {}
