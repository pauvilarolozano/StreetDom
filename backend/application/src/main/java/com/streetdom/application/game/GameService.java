package com.streetdom.application.game;

import com.streetdom.application.game.command.CreateGameCommand;
import com.streetdom.application.game.command.StartGameCommand;
import com.streetdom.application.game.command.FinishGameCommand;
import com.streetdom.application.game.result.FinishGameResult;
import com.streetdom.application.game.result.CreateGameResult;
import com.streetdom.application.game.result.StartGameResult;
import com.streetdom.application.game.usecases.GameUseCase;
import com.streetdom.application.game.query.GetCurrentGameQuery;
import com.streetdom.application.game.query.GetGameSegmentsQuery;
import com.streetdom.application.game.result.CurrentGameResult;
import com.streetdom.application.game.result.GameSegmentsResult;
import com.streetdom.application.port.out.game.GameStreetSegmentRepository;
import com.streetdom.application.port.out.game.GameRepository;
import com.streetdom.application.port.out.game.PlayerRepository;
import com.streetdom.application.port.out.geolocation.GeoLocationProvider;
import com.streetdom.application.port.out.streetnetwork.StreetNetworkRepository;
import com.streetdom.domain.exception.game.EmptyGameAreaException;
import com.streetdom.domain.exception.game.GameNotFoundException;
import com.streetdom.domain.exception.game.GameNotInCreatedStateException;
import com.streetdom.domain.exception.game.PlayerNotFoundException;
import com.streetdom.domain.exception.game.PlayerAlreadyInActiveGameException;
import com.streetdom.domain.model.game.*;
import com.streetdom.domain.model.game.player.HumanPlayer;
import com.streetdom.domain.model.game.player.Player;
import com.streetdom.domain.model.game.player.PlayerRole;
import com.streetdom.domain.model.geography.GeographicArea;
import com.streetdom.domain.model.geography.GeographicCell;
import com.streetdom.domain.model.streetnetwork.StreetSegment;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class GameService implements GameUseCase {

    private final GameRepository gameRepository;
    private final GameStreetSegmentRepository gameStreetSegmentRepository;
    private final PlayerRepository playerRepository;
    private final GeoLocationProvider geoLocationProvider;
    private final StreetNetworkRepository streetNetworkRepository;
    private final GameServiceMapper mapper;
    private final GameSegmentService gameSegmentService;
    private final Clock clock;

    @Override
    @Transactional
    public Optional<CurrentGameResult> getCurrentGame(GetCurrentGameQuery query) {
        return gameRepository.findByUserIdAndStates(
                query.userId(),
                Set.of(GameState.CREATED, GameState.IN_PROGRESS)

        ).map(game -> {
            Player player = playerRepository.findPlayerByGameIdAndUserId(game.getId(),query.userId())
                    .orElseThrow(() -> new PlayerNotFoundException(query.userId(), game.getId()));

            GameSegmentsResult gameSegments =
                    gameSegmentService.getGameSegments(new GetGameSegmentsQuery(query.userId(), game.getId()));

            List<Player> otherPlayers = playerRepository.findPlayersByGameId(game.getId()).stream()
                    .filter(otherPlayer -> !otherPlayer.getId().equals(player.getId()))
                    .toList();
            return mapper.toCurrentGameResult(game, player, otherPlayers, gameSegments);
        });
    }

    @Override
    @Transactional
    public CreateGameResult createGame(CreateGameCommand command) {

        UUID userId = command.userId();

        playerRepository.findGameIdByUserIdAndGameStates(
                userId,
                Set.of(GameState.IN_PROGRESS, GameState.CREATED)
        ).ifPresent(gameId -> {
            throw new PlayerAlreadyInActiveGameException(userId, gameId);
        });

        GeographicCell originCell = geoLocationProvider.getCell(command.gpsPosition().location());
        Set<GeographicCell> playableCells = geoLocationProvider.getCellsWithinDistance(originCell,2);

        GeographicArea gameArea = geoLocationProvider.getArea(playableCells);
        List<StreetSegment> streetSegments = streetNetworkRepository.findStreetSegmentsInArea(gameArea);

        if (streetSegments.isEmpty()) {
            throw new EmptyGameAreaException();
        }

        Instant now = clock.instant();
        Game game = Game.create(now);
        gameRepository.save(game);

        UUID gameId = game.getId();

        List<GameStreetSegment> gameStreetSegments = streetSegments.stream()
                .map(segment -> GameStreetSegment.create(gameId, segment.getId()))
                .toList();

        gameStreetSegmentRepository.saveAll(gameStreetSegments);

        Player player = HumanPlayer.create(gameId, now, userId);
        playerRepository.save(player);

        return new CreateGameResult(gameId, game.getState());
    }


    @Override
    @Transactional
    public StartGameResult startGame(StartGameCommand command) {
        UUID gameId = command.gameId();
        UUID userId = command.userId();

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));

        if (game.getState() != GameState.CREATED) {
            throw new GameNotInCreatedStateException(gameId);
        }

        Player player = playerRepository.findPlayerByGameIdAndUserId(gameId,userId)
                .orElseThrow(() -> new PlayerNotFoundException(userId, gameId));

        // TODO: Guarantee single active game per user under concurrent game activation requests.
        playerRepository.findOtherGameIdsByUserIdAndStates(
                userId,
                Set.of(GameState.CREATED, GameState.IN_PROGRESS),
                gameId
        ).stream().findFirst().ifPresent(activeGameId -> {
            throw new PlayerAlreadyInActiveGameException(userId, activeGameId);
        });

        //TODO modificar esta asignacion en el futuro
        player.assignRole(PlayerRole.INFECTED);
        playerRepository.save(player);

        game.start(clock.instant());
        gameRepository.save(game);

        return mapper.toStartGameResult(game, player);
    }

    @Override
    @Transactional
    public FinishGameResult finishGame(FinishGameCommand command) {
        UUID gameId = command.gameId();
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));

        if (!playerRepository.existsByGameIdAndUserId(gameId,command.userId())) {
            throw new PlayerNotFoundException(command.userId(), gameId);
        }

        game.finish(clock.instant());
        gameRepository.save(game);

        return mapper.toFinishGameResult(game);
    }
}
