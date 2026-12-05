package com.streetdom.adapters.in.web.game.response;

import com.streetdom.domain.model.game.player.PlayerRole;
import com.streetdom.domain.model.game.player.PlayerType;

import java.time.Instant;
import java.util.UUID;

public record PlayerResponse(
        UUID id,
        UUID gameId,
        PlayerRole role,
        Instant joinedAt,
        PlayerType type
) {}
