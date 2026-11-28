package com.streetdom.adapters.out.persistence.game;

import com.streetdom.adapters.out.persistence.game.entities.GameStreetSegmentEntity;
import com.streetdom.adapters.out.persistence.game.jpa.GameStreetSegmentJpaRepository;
import com.streetdom.adapters.out.persistence.game.mapper.GameStreetSegmentMapper;
import com.streetdom.adapters.out.persistence.streetnetwork.mapper.GeometryMapper;
import com.streetdom.application.port.out.game.GameStreetSegmentRepository;
import com.streetdom.domain.model.game.GameStreetSegment;
import com.streetdom.domain.model.geography.Location;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class GameStreetSegmentPersistenceAdapter implements GameStreetSegmentRepository {

    private final GameStreetSegmentJpaRepository gameStreetSegmentJpaRepository;
    private final GameStreetSegmentMapper mapper;
    private final GeometryMapper geometryMapper;

    @Override
    public List<GameStreetSegment> findByGameId(UUID gameId) {
        return gameStreetSegmentJpaRepository.findAllByIdGameId(gameId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<GameStreetSegment> findByStreetSegmentIdsAndGameId(Set<UUID> streetSegmentIds, UUID gameId) {
        if (streetSegmentIds.isEmpty()) {
            return List.of();
        }

        return gameStreetSegmentJpaRepository.findAllByIdGameIdAndIdStreetSegmentIdIn(gameId, streetSegmentIds)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Set<UUID> findMatchingStreetSegmentIds(UUID gameId, List<Location> trace, double radiusMeters) {
        return gameStreetSegmentJpaRepository.findMatchingStreetSegmentIds(
                gameId, geometryMapper.toLineString(trace).toText(), radiusMeters);
    }

    @Override
    public void saveAll(List<GameStreetSegment> gameStreetSegments) {
        List<GameStreetSegmentEntity> entities = gameStreetSegments.stream()
                .map(mapper::toEntity)
                .toList();

        gameStreetSegmentJpaRepository.saveAll(entities);
    }
}
