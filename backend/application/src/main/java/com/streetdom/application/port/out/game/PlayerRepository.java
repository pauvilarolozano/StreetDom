package com.streetdom.application.port.out.game;

import com.streetdom.domain.model.game.player.Player;
import com.streetdom.domain.model.game.GameState;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface PlayerRepository {
    Optional<Player> findPlayerByGameIdAndUserId(UUID gameId, UUID userId);
    boolean existsByGameIdAndUserId(UUID gameId, UUID userId);

    Optional<UUID> findGameIdByUserIdAndGameStates(UUID id, Collection<GameState> states);

    void save(Player player);


}
