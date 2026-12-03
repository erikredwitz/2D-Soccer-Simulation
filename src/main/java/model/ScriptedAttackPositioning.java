package model;

import java.util.List;

import static model.ScriptedStrategy.MAN_COVERAGE_DISTANCE;
import static model.ScriptedStrategy.PASS_WAY_ANGLE;

public class ScriptedAttackPositioning implements ScriptedAction{
    private Player perspectivePlayer;
    private Ball ball;
    private TwoDimVector opponentGoalPos;
    private List<Player> teamIncludingPerspective;
    private List<Player> opponents;
    private List<Player> players;

    public ScriptedAttackPositioning(DetailedDecisionInput detailedDecisionInput) {
        this.perspectivePlayer = detailedDecisionInput.perspectivePlayer();
        this.ball = detailedDecisionInput.ball();
        this.opponentGoalPos = detailedDecisionInput.opponentGoalPos();
        this.teamIncludingPerspective = detailedDecisionInput.teamIncludingPerspective();
        this.opponents = detailedDecisionInput.opponents();
        this.players = detailedDecisionInput.players();
    }


    @Override
    public boolean isSuccessExpected() {
        return false;
    }

    @Override
    public StrategyOutput decideAction() {
        //TODO: freilaufen verbessern
        //das hier ist gerade nur freilaufen und ziemlich schlechtes freilaufen
        TwoDimVector acc = new TwoDimVector(0, 0);
        int factor;
        if (Utility.isCovered(ball, perspectivePlayer.getPosition(),
            opponents, (float) MAN_COVERAGE_DISTANCE, PASS_WAY_ANGLE)) { //isCovered-Berechnungen auch als static field speichern für alle (optional, je nachdem ob man unterschiedliche Entscheidungsprozesse erlauben will)
            factor = 1;
        } else {
            factor = 0;
        }
        acc.add(
            ball.getPosition().getDifference(perspectivePlayer.getPosition()).scaledWith(factor)
                .getNormedVector());
        //acc.add(opponentGoalPos.getDifference(perspectivePlayer.getPosition()).scaledWith(factor).getNormedVector());
        return new StrategyOutput(acc, 1, ShotMode.LET_THROUGH, new TwoDimVector(0, 0), 0);
    }
}
