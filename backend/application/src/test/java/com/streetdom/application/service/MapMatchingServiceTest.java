package com.streetdom.application.service;

import com.streetdom.application.port.out.game.GameStreetSegmentRepository;
import com.streetdom.application.streetnetwork.matching.MapMatchingService;
import com.streetdom.application.port.out.streetnetwork.matching.MapMatchingProvider;
import com.streetdom.application.port.out.streetnetwork.StreetNetworkRepository;
import com.streetdom.domain.model.geography.GpsPosition;
import com.streetdom.domain.model.geography.Location;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MapMatchingServiceTest {

    @Mock
    private MapMatchingProvider mapMatchingProvider;

    @Mock
    private StreetNetworkRepository streetNetworkRepository;

    @Mock
    private GameStreetSegmentRepository gameStreetSegmentRepository;

    @InjectMocks
    private MapMatchingService mapMatchingService;

    @Test
    void shouldMatchOrderedDistinctGpsTraceAgainstGameSegments() {
        UUID gameId = UUID.randomUUID();
        UUID streetSegmentId = UUID.randomUUID();
        Instant startTime = Instant.parse("2026-11-18T23:05:56.216Z");
        GpsPosition start = new GpsPosition(new Location(41.3716748, 2.1407572), startTime, 13.5);
        GpsPosition end = new GpsPosition(new Location(41.371569, 2.1406089), startTime.plusSeconds(13), 14.0);

        when(gameStreetSegmentRepository.findMatchingStreetSegmentIds(
                gameId, List.of(start.location(), end.location()), 13.75))
                .thenReturn(Set.of(streetSegmentId));

        assertEquals(Set.of(streetSegmentId), mapMatchingService.match(gameId, List.of(end, start, start)));
        verifyNoInteractions(mapMatchingProvider, streetNetworkRepository);
    }


}
