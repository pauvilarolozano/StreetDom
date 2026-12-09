package com.streetdom.adapters.out.persistence.game.mapper;

import com.streetdom.adapters.out.persistence.game.entities.PlayerEntity;
import com.streetdom.domain.model.game.player.BotPlayer;
import com.streetdom.domain.model.game.player.HumanPlayer;
import com.streetdom.domain.model.game.player.Player;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PlayerMapper {

    public Player toDomain(PlayerEntity entity) {

        return switch (entity.getType()) {
            case HUMAN -> new HumanPlayer(
                    entity.getId(),
                    entity.getGameId(),
                    entity.getRole(),
                    entity.getJoinedAt(),
                    entity.getUserId()
            );
            case BOT -> new BotPlayer(
                    entity.getId(),
                    entity.getGameId(),
                    entity.getRole(),
                    entity.getJoinedAt()
            );
        };
    }

    public PlayerEntity toEntity(Player player) {
        UUID userId;
        if (player instanceof HumanPlayer human) {
            userId = human.getUserId();
        } else if (player instanceof BotPlayer) {
            userId = null;
        } else {
            throw new IllegalArgumentException(
                    "Unsupported player subtype: " + player.getClass().getName()
            );
        }

        return PlayerEntity.builder()
                .id(player.getId())
                .gameId(player.getGameId())
                .userId(userId)
                .type(player.getType())
                .role(player.getRole())
                .joinedAt(player.getJoinedAt())
                .build();
    }
}
