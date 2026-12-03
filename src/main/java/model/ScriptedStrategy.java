package model;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.lang.Math.PI;
import static java.lang.Math.min;

public class ScriptedStrategy implements Strategy {

    public static final double PASS_WAY_ANGLE = 15 * Math.PI / 180;
    public static final int MIN_PASS_DISTANCE = 10;
    public static final int MAN_COVERAGE_DISTANCE = 4 * Player.PLAYER_RADIUS;
    public static final int DRIBBLING_DIRECTION_SIMULATION_STEPS = 5;
    private static final Map<Situation, Player> NEXT_BALL_CONTACT_MAP = new HashMap<>();


    @Override
    public StrategyOutput decide(Situation situation, Player perspectivePlayer) {
        Ball ball = situation.getBall();
        var players = situation.getPlayers();
        Player nextBallContactPlayer;
        if (NEXT_BALL_CONTACT_MAP.containsKey(situation)) {
            nextBallContactPlayer = NEXT_BALL_CONTACT_MAP.get(situation);
        } else {
            int contactId = Utility.determineNextBallContactPlayer(players, ball);
            nextBallContactPlayer = players.stream().filter(x -> x.getId() == contactId).findFirst()
                .get(); //es muss enthalten sein deshalb kein isPresent-check
            NEXT_BALL_CONTACT_MAP.put(situation, nextBallContactPlayer);
        }
        TwoDimVector opponentGoalPos = Game.getGoalCenter(!perspectivePlayer.isTeamRed());
        List<Player> teamIncludingPerspective = new LinkedList<>();
        List<Player> opponents = new LinkedList<>();
        //todo CoveredAngleInterval irgendwo einbauen fürs Passen und evtl. auch für andere Sachen, nochmal schauen
        for (var element : players) {
            if (element.isTeamRed() == perspectivePlayer.isTeamRed()) {
                teamIncludingPerspective.add(element);
            } else {
                opponents.add(element);
            }
        }
        if (nextBallContactPlayer.getId() != perspectivePlayer.getId()) {
            //Ballbesitz in eigenem Team: freilaufen. Ballbesitz in Gegnerteam: Gegner decken, ballführenden Gegner angreifen
            return decideWithoutBall(new DetailedDecisionInput(perspectivePlayer, ball, opponentGoalPos, teamIncludingPerspective,
                opponents, players, nextBallContactPlayer));
        } else {
            //schießen, passen, dribbeln
            return decideWithBall(new DetailedDecisionInput(perspectivePlayer, ball, opponentGoalPos,
                teamIncludingPerspective,
                opponents, players, nextBallContactPlayer));
        }
    }


    private StrategyOutput decideWithBall(DetailedDecisionInput detailedDecisionInput) {
        ScriptedShooting scriptedShooting = new ScriptedShooting(detailedDecisionInput);
        if(scriptedShooting.isSuccessExpected()){
            return scriptedShooting.decideAction();
        }
        ScriptedPassing scriptedPassing = new ScriptedPassing(detailedDecisionInput);
        if(scriptedPassing.isSuccessExpected()){
            return scriptedPassing.decideAction();
        }
        return scriptedShooting.decideAction();
    }

    private StrategyOutput decideWithoutBall(DetailedDecisionInput detailedDecisionInput) {
        if (detailedDecisionInput.nextBallContactPlayer().isTeamRed() != detailedDecisionInput.perspectivePlayer().isTeamRed()) {
            return decideWithoutBallDefending(detailedDecisionInput);
        } else {
            return decideWithoutBallAttacking(detailedDecisionInput);
        }
    }

    private StrategyOutput decideWithoutBallDefending(DetailedDecisionInput detailedDecisionInput) {

        ScriptedDefending defending = new ScriptedDefending(detailedDecisionInput);
        return defending.decideAction();
    }

    private StrategyOutput decideWithoutBallAttacking(DetailedDecisionInput detailedDecisionInput) {
        ScriptedAttackPositioning scriptedAttackPositioning = new ScriptedAttackPositioning(detailedDecisionInput);
        return scriptedAttackPositioning.decideAction();

    }




    @Override
    public TwoDimVector getKickOffPosition() {
        return new TwoDimVector(Game.PITCH_LENGTH * 0.1, 0);
    }

}


