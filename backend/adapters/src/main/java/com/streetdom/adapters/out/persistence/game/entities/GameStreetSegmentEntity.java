package com.streetdom.adapters.out.persistence.game.entities;

import com.streetdom.domain.model.game.StreetSegmentState;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "game_street_segment")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class GameStreetSegmentEntity {

    @EmbeddedId
    private GameStreetSegmentId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false)
    private StreetSegmentState state;

}
