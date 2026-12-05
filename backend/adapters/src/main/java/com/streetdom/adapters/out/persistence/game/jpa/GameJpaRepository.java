package com.streetdom.adapters.out.persistence.game.jpa;

import com.streetdom.adapters.out.persistence.game.entities.GameEntity;
import com.streetdom.domain.model.game.GameState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface GameJpaRepository extends JpaRepository<GameEntity, UUID> {

    @Query("""
        SELECT g
        FROM GameEntity g, PlayerEntity p
        WHERE p.gameId = g.id
          AND p.userId = :userId
          AND g.state IN :states
        """)
    Optional<GameEntity> findByUserIdAndStates(
            @Param("userId") UUID userId,
            @Param("states") Collection<GameState> states
    );

}
