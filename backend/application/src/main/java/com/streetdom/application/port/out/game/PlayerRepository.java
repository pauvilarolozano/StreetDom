package com.streetdom.application.port.out.game;

import com.streetdom.domain.model.game.player.Player;
import com.streetdom.domain.model.game.GameState;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlayerRepository {
    Optional<Player> findPlayerByGameIdAndUserId(UUID gameId, UUID userId);
    List<Player> findPlayersByGameId(UUID gameId);
    boolean existsByGameIdAndUserId(UUID gameId, UUID userId);

    Optional<UUID> findGameIdByUserIdAndGameStates(UUID id, Collection<GameState> states);
    List<UUID> findOtherGameIdsByUserIdAndStates(
            UUID userId,
            Collection<GameState> states,
            UUID currentGameId
    );

    void save(Player player);


}
