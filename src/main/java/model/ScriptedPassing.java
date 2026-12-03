package model;

import java.util.List;

public class ScriptedPassing implements ScriptedAction{

    private Player perspectivePlayer;
    private Ball ball;
    private TwoDimVector opponentGoalPos;
    private List<Player> teamIncludingPerspective;
    private List<Player> opponents;
    private List<Player> players;

    public ScriptedPassing(DetailedDecisionInput detailedDecisionInput) {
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
        return null;
    }
}
