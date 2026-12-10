package com.streetdom.adapters.out.persistence.game;

import com.streetdom.adapters.out.persistence.game.jpa.PlayerJpaRepository;
import com.streetdom.adapters.out.persistence.game.mapper.PlayerMapper;
import com.streetdom.application.port.out.game.PlayerRepository;
import com.streetdom.domain.model.game.player.Player;
import com.streetdom.domain.model.game.GameState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PlayerPersistenceAdapter implements PlayerRepository {

    private final PlayerJpaRepository playerJpaRepository;
    private final PlayerMapper mapper;

    @Override
    public Optional<Player> findPlayerByGameIdAndUserId(UUID gameId, UUID userId) {
        return playerJpaRepository.findPlayerByGameIdAndUserId(gameId, userId)
                .map(mapper::toDomain);
    }

    @Override
    public List<Player> findPlayersByGameId(UUID gameId) {
        return playerJpaRepository.findAllByGameId(gameId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public boolean existsByGameIdAndUserId(UUID gameId, UUID userId) {
        return playerJpaRepository.existsByGameIdAndUserId(gameId, userId);
    }

    @Override
    public Optional<UUID> findGameIdByUserIdAndGameStates(UUID id, Collection<GameState> states) {
        return playerJpaRepository.findGameIdByUserIdAndGameStates(id, states);
    }

    @Override
    public List<UUID> findOtherGameIdsByUserIdAndStates(
            UUID userId,
            Collection<GameState> states,
            UUID currentGameId
    ) {
        return playerJpaRepository.findOtherGameIdsByUserIdAndStates(userId, states, currentGameId);
    }

    @Override
    public void save(Player player) {
        playerJpaRepository.save(mapper.toEntity(player));
    }
}
