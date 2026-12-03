package model;

import java.util.LinkedList;
import java.util.List;

import static java.lang.Math.PI;
import static java.lang.Math.nextAfter;
import static model.ScriptedStrategy.DRIBBLING_DIRECTION_SIMULATION_STEPS;
import static model.ScriptedStrategy.MAN_COVERAGE_DISTANCE;
import static model.ScriptedStrategy.MIN_PASS_DISTANCE;
import static model.ScriptedStrategy.PASS_WAY_ANGLE;

public class ScriptedShooting implements ScriptedAction {

    private Player perspectivePlayer;
    private Ball ball;
    private TwoDimVector opponentGoalPos;
    private List<Player> teamIncludingPerspective;
    private List<Player> opponents;
    private List<Player> players;
    private Player nextBallContactPlayer;

    public ScriptedShooting(DetailedDecisionInput detailedDecisionInput) {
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
        TwoDimVector bodyAccelerationDirection;
        //hier gilt nextBallContactPlayer == perspectivePlayer
        Player simulationPerspectivePlayer = perspectivePlayer.createCopy();
        var accDecision = Utility.determineBodyAccelerationForFastestBallContact(simulationPerspectivePlayer, ball);
        bodyAccelerationDirection = accDecision.direction();
        var bodyAccelerationStrength = accDecision.strength();

        //Übers Schießen nicht nur im Fall canPlayerShoot nachdenken, auch sonst
        TwoDimVector target = opponentGoalPos;
        double shotStrength = 1;
        List<Player> passOptions = new LinkedList<>(teamIncludingPerspective);
        boolean dribble = false;
        TwoDimVector shotDirection = null;
        while (Utility.isCovered(ball, target, opponents, MAN_COVERAGE_DISTANCE, PASS_WAY_ANGLE) ||
            (target != opponentGoalPos && target.getDistanceTo(perspectivePlayer.getPosition()) < MIN_PASS_DISTANCE)) {
            Player bestPassOption =
                Utility.getClosestElementToPos(passOptions, opponentGoalPos);
            if (bestPassOption.getId() == perspectivePlayer.getId()) {
                var closestOpponent = Utility.getClosestElementToPos(opponents, perspectivePlayer.getPosition());
                double distance = 0;
                if (closestOpponent != null) {
                    distance = closestOpponent.getDistanceToPlayer(perspectivePlayer);
                }
                if (distance > 10 * Player.PLAYER_RADIUS) {
                    dribble = true;
                    target = opponentGoalPos;
                    ShotDecision shotDecision =
                        determineSimpleDribblingDecsion();
                    shotDirection = shotDecision.direction();
                    shotStrength = shotDecision.strength();
                    break;
                }
            }
            passOptions.remove(bestPassOption);
            if (passOptions.isEmpty()) {
                break;
            }
            assert bestPassOption != null;
            //TODO: Zielposition des Passes optimieren (siehe „wohin passen.png“)
            target = bestPassOption.getPosition();
        }

        if (!dribble) {
            shotDirection = target.getDifference(perspectivePlayer.getPosition());
        }
        ShotMode shotMode = dribble ? ShotMode.SET_VELOCITY : ShotMode.ADD_VELOCITY;
        return new StrategyOutput(bodyAccelerationDirection, bodyAccelerationStrength, shotMode, shotDirection,
            shotStrength);
    }

    private ShotDecision determineSimpleDribblingDecsion() {
        TwoDimVector goalDirectionFromBall = opponentGoalPos.getDifference(ball.getPosition());
        int steps = DRIBBLING_DIRECTION_SIMULATION_STEPS;
        for (int i = 0; i < steps; i++) {
            int offsetDirection = 0;
            if (i > 0) {
                if (i % 2 == 0) {
                    offsetDirection = 1;
                } else {
                    offsetDirection = -1;
                }
            }
            var direction = goalDirectionFromBall.rotated(2 * offsetDirection * PI / (steps - 1));
            double dribblingStrength = 1.01 * Player.MAX_PLAYER_VELOCITY / Player.MAX_SHOT_VELOCITY;
            while (dribblingStrength > 0.05) {
                boolean isDirectionOpen = true;
                for (var opponent : opponents) {
                    var distance = opponent.getDistanceToPlayer(perspectivePlayer);
                    var angleDifference =
                        opponent.getPosition().getDifference(perspectivePlayer.position).getAngleInRadians() -
                            direction.getAngleInRadians();
                    if (distance < 20 * Player.PLAYER_RADIUS && Math.abs(angleDifference) < PI / 10) {
                        isDirectionOpen = false;
                        break;
                    }
                }
                if (isDirectionOpen) {
                    return new ShotDecision(direction, dribblingStrength);
                } else {
                    dribblingStrength -= 0.1;
                }
            }

        }
        return new ShotDecision(goalDirectionFromBall.rotated(PI / 10.0), Player.MAX_SHOT_VELOCITY);
    }


    //hier war etwas falsch, als ich das benutzt habe, hat er gar nicht mehr geschossen
    //hab ball.setVelocity hinzugefügt, könnte jetzt vielleicht klappen. kann ich später testen
    private ShotDecision determineBestDribblingDecision(Player perspective, List<Player> players,
                                                        Ball ball, TwoDimVector opponentGoalPos) {


        //finde erstbeste Dribblingmöglichkeit durch Simulation:
        // anfangen eher stark (für ein Dribbling, aber nicht volle Stärke, soll ja kein Schuss sein, Schuss wurde ja schon ausgeschlossen) nach vorne in Richtung gegnerisches Tor,
        // dann andere Stärken und andere Richtungen ausprobieren
        //in der besten Reihenfolge absteigend durchgehen damit man direkt weiter machen kann wenn eine funktioniert
        //beste Reihenfolge zur Einfachheit erstmal nur unter Berücksichtigung der Ballposition und nicht der Mitspielerpositionierung was man ja auch tun könnte
        //man könnte ja auch dribbeln um einen Passweg zu finden

        //erstmal einfache Variante mit 10 Schritten, nur Richtung prüfen, Standarddribblingstärke benutzen
        //nicht simulieren, weil man ja als nextBallcontact player zählt, wenn man den Ball berührt
        //also könnte man vielleicht schauen ob man irgendwann den Ball nicht berührt und ihn dann wieder als erstes einholt
        //so könnte man dribbeln
        //aber man könnte ja vielleicht auch mit sehr enger Ballführung dribbeln so dass man den Ball dauerhaft mit dem Kreis berührt wenn der cooldown dafür reicht
        // also es ist ja eher entscheidend ob Gegner in dem Bereich sind wo man hinlaufen will
        //also einfach schauen ob da Leute im Umkreis sind in der Richtung
        //so: aktuelle Pos + Stückchen in Dribblingrichtung nehmen und dann schauen ist im Umkreis von x pixeln da ein Gegner
        //Beim Bestimmen von x orientieren an der Größe eines Spielers
        //und Stärke für shot velocity beim Dribbling kann man machen indem man sich orientiert an 1.5* (max player velocity / max shot velocity)

        //doch die Sache mit nextContactPlayer simulieren weil da der Schuss-Cooldown berücksichtigt wird


        TwoDimVector goalDirectionFromBall = opponentGoalPos.getDifference(ball.getPosition());
        int steps = DRIBBLING_DIRECTION_SIMULATION_STEPS;
        for (int i = 0; i < steps; i++) {
            int offsetDirection = 0;
            if (i > 0) {
                if (i % 2 == 0) {
                    offsetDirection = 1;
                } else {
                    offsetDirection = -1;
                }
            }
            var direction = goalDirectionFromBall.rotated(2 * offsetDirection * PI / (steps - 1));
            double dribblingStrength = 1.1 * Player.MAX_PLAYER_VELOCITY / Player.MAX_SHOT_VELOCITY;
            while (dribblingStrength > 0.05) {
                Ball simulationBall = ball.createCopy();
                simulationBall.setVelocity(direction.scaledWith(dribblingStrength / Player.MAX_SHOT_VELOCITY));
                List<Player> simuPlayers = Utility.createSimuPlayers(players);
                var nextBallContactPlayerId = Utility.determineNextBallContactPlayer(simuPlayers, simulationBall);
                var optional = players.stream().filter(x -> x.getId() == nextBallContactPlayerId).findFirst();
                var nextBallContactPlayer = optional.get();
                if (nextBallContactPlayer.isTeamRed() == perspective.isTeamRed()) {
                    return new ShotDecision(direction, dribblingStrength);
                }
                dribblingStrength -= 0.1;
            }

        }
        return new ShotDecision(goalDirectionFromBall.rotated(PI / 10.0), Player.MAX_SHOT_VELOCITY);
    }
}
