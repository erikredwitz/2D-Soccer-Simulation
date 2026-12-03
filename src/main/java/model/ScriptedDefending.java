package model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ScriptedDefending implements ScriptedAction {


    private Player perspectivePlayer;
    private Ball ball;
    private TwoDimVector opponentGoalPos;
    private List<Player> teamIncludingPerspective;
    private List<Player> opponents;
    private List<Player> players;
    private Player nextBallContactPlayer;

    public ScriptedDefending(DetailedDecisionInput detailedDecisionInput) {
        this.perspectivePlayer = detailedDecisionInput.perspectivePlayer();
        this.ball = detailedDecisionInput.ball();
        this.opponentGoalPos = detailedDecisionInput.opponentGoalPos();
        this.teamIncludingPerspective = detailedDecisionInput.teamIncludingPerspective();
        this.opponents = detailedDecisionInput.opponents();
        this.players = detailedDecisionInput.players();
        this.nextBallContactPlayer = detailedDecisionInput.nextBallContactPlayer();
    }
    @Override
    public boolean isSuccessExpected() {
        return false;
    }

    @Override
    public StrategyOutput decideAction() {
        //Zuteilungsalgorithmus beim Verteidigen: min max Distanz, die Verteidiger laufen muss
        //also erst bei allen eigenen Teammitgliedern schauen, was ist die Distanz zum nächsten defendigTarget(defendingTarget= Ball oder nicht ballführender Gegner)
        // dann schauen, welches eigene Teammitglied ist diese kürzeste Distanz am größten
        //dieser Spieler hat Vorrang bei der Zuteilung und diese Zuteilung wird dann gestrichen aus der Liste
        List<TwoDimVector> defendingTargets = new ArrayList<>(
            opponents.stream().filter(o -> o != nextBallContactPlayer).map(Player::getPosition).toList());
        List<Player> teamLeftForMapping = new ArrayList<>(teamIncludingPerspective);
        TwoDimVector ballPosition = ball.getPosition();
        defendingTargets.add(ballPosition);
        Map<Player, TwoDimVector> closestTargetMapping = new HashMap<>();
        while (!defendingTargets.isEmpty()) {
            for (var playerToMap : teamLeftForMapping) {
                Optional<TwoDimVector> closestTarget = defendingTargets.stream()
                    .min(Comparator.comparingDouble(o -> o.getDistanceTo(playerToMap.getPosition())));
                closestTargetMapping.put(playerToMap, closestTarget.get());
            }
            var nextMappingPlayerOptional = teamLeftForMapping.stream()
                .max(Comparator.comparingDouble(o -> o.getPosition().getDistanceTo(closestTargetMapping.get(o))));
            Player nextMappingPlayer = nextMappingPlayerOptional.orElseGet(teamLeftForMapping::getFirst);
            TwoDimVector nextTarget = closestTargetMapping.get(nextMappingPlayer);
            if (nextMappingPlayer == perspectivePlayer) {
                final StrategyOutput strategyOutput =
                    Utility.getStrategyOutputForFastestWayToPosition(perspectivePlayer, nextTarget);
                return strategyOutput;
            } else {
                //Spieler und zugehöriges Ziel streichen und weiter machen
                teamLeftForMapping.remove(nextMappingPlayer);
                defendingTargets.remove(nextTarget);
            }
        }
        //Man muss die komplette Zuteilung bestimmen damit das nicht passiert
        final StrategyOutput strategyOutput =
            Utility.getStrategyOutputForFastestWayToPosition(perspectivePlayer, ballPosition);
        return strategyOutput;
        //Man stoppt man den Ball dann (wenn man ihn abkriegt, bevor man die Schusseinstellung ändern konnte).
    }
}
