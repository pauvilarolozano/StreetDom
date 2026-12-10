package com.streetdom.adapters.out.persistence.game.jpa;

import com.streetdom.adapters.out.persistence.game.entities.PlayerEntity;
import com.streetdom.domain.model.game.GameState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlayerJpaRepository extends JpaRepository<PlayerEntity, UUID> {


    Optional<PlayerEntity> findPlayerByGameIdAndUserId(UUID gameId, UUID userId);
    List<PlayerEntity> findAllByGameId(UUID gameId);
    boolean existsByGameIdAndUserId(UUID gameId, UUID userId);

    @Query("""
    SELECT g.id
    FROM PlayerEntity p, GameEntity g
    WHERE p.gameId = g.id
      AND p.userId = :userId
      AND g.state IN :states
    """)
    Optional<UUID> findGameIdByUserIdAndGameStates(
            @Param("userId") UUID userId,
            @Param("states") Collection<GameState> states
    );

    @Query("""
    SELECT g.id
    FROM PlayerEntity p, GameEntity g
    WHERE p.gameId = g.id
      AND p.userId = :userId
      AND g.state IN :states
      AND g.id <> :currentGameId
    """)
    List<UUID> findOtherGameIdsByUserIdAndStates(
            @Param("userId") UUID userId,
            @Param("states") Collection<GameState> states,
            @Param("currentGameId") UUID currentGameId
    );

}
