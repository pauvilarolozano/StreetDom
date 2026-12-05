package com.streetdom.application.game;

import com.streetdom.application.game.result.FinishGameResult;
import com.streetdom.application.game.result.PlayerResult;
import com.streetdom.application.game.result.StartGameResult;
import com.streetdom.application.game.result.CurrentGameResult;
import com.streetdom.application.game.result.GameSegmentsResult;
import com.streetdom.domain.model.game.Game;
import com.streetdom.domain.model.game.player.Player;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class GameServiceMapper {

    public CurrentGameResult toCurrentGameResult(
            Game game,
            Player currentPlayer,
            List<Player> otherPlayers,
            GameSegmentsResult gameSegments
    ) {
        return new CurrentGameResult(
                game.getId(),
                game.getState(),
                game.getCreatedAt(),
                game.getStartedAt(),
                game.getFinishedAt(),
                toPlayerResult(currentPlayer),
                otherPlayers.stream().map(this::toPlayerResult).toList(),
                gameSegments.segments()
        );
    }

    public StartGameResult toStartGameResult(Game game, Player player) {
        return new StartGameResult(
                game.getId(),
                game.getState(),
                game.getStartedAt(),
                toPlayerResult(player)
        );
    }

    public FinishGameResult toFinishGameResult(Game game) {
        return new FinishGameResult(
                game.getId(),
                game.getState(),
                game.getFinishedAt()
        );
    }

    public PlayerResult toPlayerResult(Player player) {
        return new PlayerResult(
                player.getId(),
                player.getGameId(),
                player.getType(),
                player.getRole(),
                player.getJoinedAt()
        );
    }
}
