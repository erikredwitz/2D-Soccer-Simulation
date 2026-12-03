package model;

import java.util.List;

public record DetailedDecisionInput(Player perspectivePlayer, Ball ball, TwoDimVector opponentGoalPos,
                                    List<Player> teamIncludingPerspective, List<Player> opponents, List<Player> players, Player nextBallContactPlayer) {
}
