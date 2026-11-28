package com.streetdom.application.streetnetwork.matching;

import com.streetdom.application.port.out.game.GameStreetSegmentRepository;
import com.streetdom.domain.model.geography.GpsPosition;
import com.streetdom.domain.model.geography.Location;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MapMatchingService {

    private static final double DEFAULT_ACCURACY_METERS = 15;
    private static final double MIN_RADIUS_METERS = 3;
    private static final double MAX_RADIUS_METERS = 15;

    private final GameStreetSegmentRepository gameStreetSegmentRepository;

    public Set<UUID> match(UUID gameId, List<GpsPosition> positions) {

        List<GpsPosition> ordered = positions.stream()
                .distinct()
                .sorted(Comparator.comparing(GpsPosition::recordedAt))
                .toList();

        List<Location> trace = new ArrayList<>();
        for (GpsPosition position : ordered) {
            if (trace.isEmpty() || !trace.getLast().equals(position.location())) {
                trace.add(position.location());
            }
        }
        if (trace.size() < 2) {
            return Set.of();
        }

        double[] accuracies = ordered.stream()
                .map(GpsPosition::accuracyMeters)
                .filter(value -> value != null && Double.isFinite(value))
                .mapToDouble(Double::doubleValue)
                .sorted()
                .toArray();

        double median = accuracies.length == 0 ? DEFAULT_ACCURACY_METERS
                : accuracies[(accuracies.length - 1) / 2] / 2 + accuracies[accuracies.length / 2] / 2;

        return gameStreetSegmentRepository.findMatchingStreetSegmentIds(
                gameId, trace, Math.clamp(median, MIN_RADIUS_METERS, MAX_RADIUS_METERS));
    }

}
