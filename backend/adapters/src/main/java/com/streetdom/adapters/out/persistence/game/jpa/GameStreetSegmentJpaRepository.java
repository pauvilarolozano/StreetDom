package com.streetdom.adapters.out.persistence.game.jpa;

import com.streetdom.adapters.out.persistence.game.entities.GameStreetSegmentEntity;
import com.streetdom.adapters.out.persistence.game.entities.GameStreetSegmentId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface GameStreetSegmentJpaRepository extends JpaRepository<GameStreetSegmentEntity, GameStreetSegmentId> {
    @Query(value = """
        WITH legs AS (
            SELECT part.path[1] AS leg_id, part.geom AS line,
                   ST_Buffer(CAST(part.geom AS geography), :radiusMeters, 'endcap=flat') AS corridor
            FROM ST_DumpSegments(ST_GeomFromText(:traceWkt, 4326)) part
        ), pieces AS (
            SELECT leg.leg_id, leg.line, ss.id, piece.geom
            FROM legs leg
            JOIN street_segment ss
              ON ST_DWithin(CAST(ss.geometry AS geography), CAST(leg.line AS geography), :radiusMeters)
            JOIN game_street_segment gs ON gs.street_segment_id = ss.id AND gs.game_id = :gameId
            CROSS JOIN LATERAL ST_Dump(ST_CollectionExtract(ST_Intersection(
                ss.geometry, CAST(leg.corridor AS geometry)), 2)) piece
        ), projected AS (
            SELECT leg_id, line, id, geom,
                   ST_LineLocatePoint(line, ST_StartPoint(geom)) AS a,
                   ST_LineLocatePoint(line, ST_EndPoint(geom)) AS b
            FROM pieces
        ), candidates AS (
            SELECT leg_id, line, id, geom, LEAST(a, b) AS start_at, GREATEST(a, b) AS end_at
            FROM projected
            WHERE a <> b
              AND ABS(a - b) * ST_Length(CAST(line AS geography)) >= 0.7 * ST_Length(CAST(geom AS geography))
        ), boundaries AS (
            SELECT leg_id, start_at AS position FROM candidates
            UNION
            SELECT leg_id, end_at FROM candidates
        ), intervals AS (
            SELECT leg_id, position AS start_at, LEAD(position) OVER (PARTITION BY leg_id ORDER BY position) AS end_at
            FROM boundaries
        ), scores AS (
            SELECT i.leg_id, i.start_at, i.end_at, c.id,
                   ST_Length(CAST(ST_LineSubstring(c.line, i.start_at, i.end_at) AS geography)) AS covered_meters,
                   MIN(ST_Distance(CAST(c.geom AS geography), CAST(
                       ST_LineInterpolatePoint(c.line, (i.start_at + i.end_at) / 2) AS geography))) AS distance
            FROM intervals i
            JOIN candidates c ON c.leg_id = i.leg_id AND c.start_at <= i.start_at AND c.end_at >= i.end_at
            GROUP BY i.leg_id, i.start_at, i.end_at, c.id, c.line
        ), ranked AS (
            SELECT id, covered_meters,
                   ROW_NUMBER() OVER (PARTITION BY leg_id, start_at ORDER BY distance, id) AS rank,
                   LEAD(distance) OVER (PARTITION BY leg_id, start_at ORDER BY distance, id) - distance AS gap
            FROM scores
        )
        SELECT id FROM ranked
        WHERE rank = 1 AND (gap IS NULL OR gap >= 0.2 * :radiusMeters)
        GROUP BY id
        HAVING SUM(covered_meters) >= 3
        """, nativeQuery = true)
    Set<UUID> findMatchingStreetSegmentIds(@Param("gameId") UUID gameId,
                                           @Param("traceWkt") String traceWkt,
                                           @Param("radiusMeters") double radiusMeters);

    List<GameStreetSegmentEntity> findAllByIdGameId(UUID gameId);

    List<GameStreetSegmentEntity> findAllByIdGameIdAndIdStreetSegmentIdIn(UUID gameId, Set<UUID> streetSegmentIds);
}
