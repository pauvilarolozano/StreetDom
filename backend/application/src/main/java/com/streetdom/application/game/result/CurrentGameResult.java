package com.streetdom.application.game.result;

import com.streetdom.domain.model.game.GameState;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

public record CurrentGameResult(
        UUID gameId,
        GameState state,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        PlayerResult currentPlayer,
        List<PlayerResult> otherPlayers,
        List<GameSegmentResult> segments
) {}
