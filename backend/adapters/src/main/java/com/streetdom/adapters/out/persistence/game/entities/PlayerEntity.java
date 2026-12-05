package com.streetdom.adapters.out.persistence.game.entities;

import com.streetdom.domain.model.game.player.PlayerRole;
import com.streetdom.domain.model.game.player.PlayerType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "player")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PlayerEntity {

    @Id
    private UUID id;

    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PlayerType type;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PlayerRole role;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;
}
