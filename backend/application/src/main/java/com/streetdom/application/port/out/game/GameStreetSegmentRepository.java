package com.streetdom.application.port.out.game;

import com.streetdom.domain.model.game.GameStreetSegment;
import com.streetdom.domain.model.geography.Location;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface GameStreetSegmentRepository {
    List<GameStreetSegment> findByGameId(UUID gameId);

    List<GameStreetSegment> findByStreetSegmentIdsAndGameId(Set<UUID> streetSegmentIds, UUID gameId);

    Set<UUID> findMatchingStreetSegmentIds(UUID gameId, List<Location> trace, double radiusMeters);

    void saveAll(List<GameStreetSegment> gameStreetSegments);
}
