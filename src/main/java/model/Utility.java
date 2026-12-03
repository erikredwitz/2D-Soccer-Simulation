package model;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static java.lang.Math.PI;
import static model.ScriptedStrategy.MAN_COVERAGE_DISTANCE;
import static model.ScriptedStrategy.PASS_WAY_ANGLE;

public class Utility {
    private Utility() {
    }

    public static double putInRange(double original, int min, int max){
        return Math.clamp(original, min, max);
    }
    public static double getAngleBetween(TwoDimVector a, TwoDimVector b){
        return a.getAngleInRadians() - b.getAngleInRadians();
    }

    public static TwoDimVector normAndScale(double percentage,
                                     TwoDimVector direction, double scalar) {
        return direction.getNormedVector()
            .scaledWith(Utility.putInRange(percentage, 0, 1) * scalar);
    }

    public static List<Player> createSimuPlayers(List<Player> players) {
        List<Player> simuPlayers = new ArrayList<>();
        for (var p : players) {
            var sp = p.createCopy();
            simuPlayers.add(sp);
        }
        return simuPlayers;
    }

    public static int determineNextBallContactPlayer(List<Player> elements, Ball ball) {
        var first = elements.getFirst();
        int minSteps = Utility.determineBodyAccelerationForFastestBallContact(first, ball).timeSteps();
        int minStepsIndex = 0;
        for (int i = 1; i < elements.size(); i++) {
            var e = elements.get(i);
            var accDecision = Utility.determineBodyAccelerationForFastestBallContact(e, ball);
            if (accDecision.timeSteps() < minSteps) {
                minSteps = accDecision.timeSteps();
                minStepsIndex = i;
            }
        }
        return elements.get(minStepsIndex).getId();
    }

    public static AccelerationDecision determineBodyAccelerationForFastestBallContact(Player perspective,
                                                                                Ball ball) {
        TwoDimVector bodyAccelerationDirection =
            new TwoDimVector(0, 0);//falls man in 300 Schritten nicht an den Ball kommt 0,0 als Beschleunigung nehmen
        //verschiedene Szenarien simulieren: Welchen Punkt soll n anpeilen, um möglichst früh an den Ball zu kommen?
        Ball scenarioBall = ball.createCopy();
        Player scenarioPlayer = perspective.createCopy();
        Player perspectiveCopy = perspective.createCopy();
        int maxSimulationLength = 300;
        int timesteps = 301;
        for (int i = 0; i < maxSimulationLength; i++) {
            if (Game.canPlayerShoot(scenarioPlayer, scenarioBall)) {
                bodyAccelerationDirection =
                    calculateAccelerationForFastestWayToPosition(perspectiveCopy.getPosition(),
                        perspectiveCopy.getVelocity(),
                        scenarioBall.position, perspectiveCopy.isTeamRed());
                timesteps = i;
                break;
            }
            scenarioPlayer.setPosition(new TwoDimVector(perspectiveCopy.getPosition()));
            scenarioPlayer.setVelocity(new TwoDimVector(perspectiveCopy.getVelocity()));
            for (int j = 1; j <= i; j++) {
                TwoDimVector accToBall =
                    calculateAccelerationForFastestWayToPosition(scenarioPlayer.position,
                        scenarioPlayer.velocity,
                        scenarioBall.position,
                        scenarioPlayer.isTeamRed());
                scenarioPlayer.setBodyAcceleration(accToBall);
                scenarioPlayer.move();
            }
            scenarioBall.move();
        }
        return new AccelerationDecision(bodyAccelerationDirection, 1, timesteps, scenarioBall.position);
    }

    public static TwoDimVector calculateAccelerationForFastestWayToPosition(TwoDimVector playerPosition,
                                                                     TwoDimVector playerVelocity,
                                                                     TwoDimVector targetPosition, boolean oldMethod) {
        if (oldMethod) {
            return oldMethodDetermineBodyAccelerationDirectionForFastestWayToPosition(playerPosition, playerVelocity,
                targetPosition);
        }
        double t1 = targetPosition.getX();
        double t2 = targetPosition.getY();
        double v1 = playerVelocity.getX();
        double v2 = playerVelocity.getY();
        double p1 = playerPosition.getX();
        double p2 = playerPosition.getY();
        double aMax = Player.BODY_ACC_MAX;
        double vMax = Player.MAX_PLAYER_VELOCITY;

        double circleMidX = p1 + v1;
        double circleMidY = p2 + v2;

        TwoDimVector circleMid = new TwoDimVector(circleMidX, circleMidY);
        TwoDimVector defaultAcceleration = targetPosition.getDifference(circleMid);
        //wenn Ziel in einem Schritt erreichbar oder wenn man aMax schon genau in Richtung Ziel ausreizen kann
        if (defaultAcceleration.getNorm() <= aMax ||
            playerVelocity.plus(defaultAcceleration.getNormedVector().scaledWith(aMax)).getNorm() <= vMax) {
            return defaultAcceleration;
        }
        TwoDimVector[] circleIntersections = getCircleIntersections(aMax, vMax, v1, v2);
        if (circleIntersections.length != 2) {
            //sollte nicht passieren
            return defaultAcceleration;
        }
        TwoDimVector s1 = playerPosition.plus(circleIntersections[0]);
        TwoDimVector s2 = playerPosition.plus(circleIntersections[1]);
        final TwoDimVector accelerationResult;
        if (s1.getDistanceTo(targetPosition) < s2.getDistanceTo(targetPosition)) {
            accelerationResult = circleIntersections[0];
        } else {
            accelerationResult = circleIntersections[1];
        }
        return accelerationResult;
    }

    public static TwoDimVector oldMethodDetermineBodyAccelerationDirectionForFastestWayToPosition(TwoDimVector playerPosition,
                                                                                           TwoDimVector playerVelocity,
                                                                                           TwoDimVector targetPosition) {
        return targetPosition.getDifference(playerPosition.plus(playerVelocity)).getNormedVector()
            .scaledWith(Player.BODY_ACC_MAX);
    }

    public static TwoDimVector[] getCircleIntersections(double aMax, double vMax, double v1, double v2) {
        double k = (aMax * aMax + v1 * v1 + v2 * v2 - vMax * vMax) / 2.0;

        if (v2 != 0) {
            // Quadratische Gleichung: (v1^2 + v2^2)x^2 - 2*k*v1*x + (k^2 - aMax^2*v2^2) = 0
            double l = v1 * v1 + v2 * v2;
            double m = -2 * k * v1;
            double n = k * k - aMax * aMax * v2 * v2;

            double discriminant = m * m - 4 * l * n;
            if (discriminant < 0) {
                return new TwoDimVector[0]; // Keine Schnittpunkte
            }

            double sqrtD = Math.sqrt(discriminant);
            double x1 = (-m + sqrtD) / (2 * l);
            double x2 = (-m - sqrtD) / (2 * l);
            double y1 = (k - v1 * x1) / v2;
            double y2 = (k - v1 * x2) / v2;

            return new TwoDimVector[] {new TwoDimVector(x1, y1), new TwoDimVector(x2, y2)};

        } else if (v1 != 0) {
            // v2 = 0 → Gerade horizontal y = ?
            double x = k / v1;
            double ySquare = aMax * aMax - x * x;
            if (ySquare < 0) {
                return new TwoDimVector[0]; // Keine Schnittpunkte
            }
            double y1 = Math.sqrt(ySquare);
            double y2 = -Math.sqrt(ySquare);
            return new TwoDimVector[] {new TwoDimVector(x, y1), new TwoDimVector(x, y2)};
        } else {
            // v1 = v2 = 0 → Kreise um selben Punkt
            if (aMax == vMax) {
                return new TwoDimVector[] {new TwoDimVector(aMax, 0), new TwoDimVector(-aMax, 0)};
            }
            return new TwoDimVector[0]; // Keine Schnittpunkte oder unendlich viele
        }
    }

    public static boolean isCovered(Ball ball, TwoDimVector target,
                              List<Player> opponents, float manCoverageDistance, double passwayAngle) {
        for (var player : opponents) {
            if (player.getPosition().getDistanceTo(target) < manCoverageDistance) {
                return true;
            }
        }
        List<Player> relevantOpponents = new LinkedList<>();
        for (var player : opponents) {
            double distancePerspectiveToTarget = ball.getPosition().getDistanceTo(target);
            double distancePlayerToPerspective = player.getPosition().getDistanceTo(ball.getPosition());
            double distancePlayerToTarget = player.getPosition().getDistanceTo(target);
            boolean playerIsRelevant = distancePlayerToPerspective < distancePerspectiveToTarget
                && distancePlayerToTarget < distancePerspectiveToTarget;
            if (playerIsRelevant) {
                relevantOpponents.add(player);
            }
        }
        if (relevantOpponents.isEmpty()) {
            return false;
        }
        TwoDimVector targetDirection = target.getDifference(ball.getPosition());
        TwoDimVector vectorForPerspectiveBase =
            targetDirection.rotated(Math.PI / 2).getNormedVector().scaledWith(Ball.BALL_RADIUS);
        TwoDimVector vectorForOpponentBase =
            targetDirection.rotated(Math.PI / 2).getNormedVector().scaledWith(Player.PLAYER_RADIUS);
        TwoDimVector firstPerspectiveBase = null;
        TwoDimVector secondPerspectiveBase = null;
        for (int i = 0; i < 2; i++) {
            int factor = 1;
            if (i == 1) {
                factor = -1;
            }
            TwoDimVector base = ball.getPosition().plus(vectorForPerspectiveBase.scaledWith(factor));
            if (i == 0) {
                firstPerspectiveBase = base;
            } else {
                secondPerspectiveBase = base;
            }
        }
        for (var player : relevantOpponents) {
            TwoDimVector firstOpponentBase = null;
            TwoDimVector secondOpponentBase = null;
            for (int i = 0; i < 2; i++) {
                int factor = -1;
                if (i == 1) {
                    factor = 1;
                }
                TwoDimVector base = player.getPosition().plus(vectorForOpponentBase.scaledWith(factor));
                if (i == 0) {
                    firstOpponentBase = base;
                } else {
                    secondOpponentBase = base;
                }
            }
            TwoDimVector firstBaseDirection = firstOpponentBase.getDifference(firstPerspectiveBase);
            TwoDimVector secondBaseDirection = secondOpponentBase.getDifference(secondPerspectiveBase);
            double firstAngleDifference = Utility.getAngleBetween(firstBaseDirection, targetDirection);
            double secondAngleDifference = Utility.getAngleBetween(secondBaseDirection, targetDirection);
            double firstAngleDistance = Math.abs(firstAngleDifference);
            while (firstAngleDistance > PI) {
                firstAngleDistance -= 2 * PI;
            }
            double secondAngleDistance = Math.abs(secondAngleDifference);
            while (secondAngleDistance > PI) {
                secondAngleDistance -= 2 * PI;
            }
            boolean playerIsInsideBounds =
                firstAngleDistance < passwayAngle || secondAngleDistance < passwayAngle;
            if (playerIsInsideBounds) {
                return true;
            }
        }
        return false;
    }

    public static Player getClosestElementToPos(List<Player> passOptions, TwoDimVector goal) {
        if (passOptions.isEmpty()) {
            return null;
        }
        double minDistance = passOptions.getFirst().getPosition().getDistanceTo(goal);
        int index = 0;
        for (int i = 1, passOptionsSize = passOptions.size(); i < passOptionsSize; i++) {
            Player e = passOptions.get(i);
            double analyzedDistance = e.getPosition().getDistanceTo(goal);
            if (analyzedDistance < minDistance) {
                index = i;
                minDistance = analyzedDistance;
            }
        }
        return passOptions.get(index);
    }

    public static StrategyOutput getStrategyOutputForFastestWayToPosition(Player perspectivePlayer,
                                                                          TwoDimVector positionToTarget) {
        return new StrategyOutput(
            Utility.calculateAccelerationForFastestWayToPosition(perspectivePlayer.getPosition(),
                perspectivePlayer.getVelocity(), positionToTarget, perspectivePlayer.isTeamRed()),
            1, ShotMode.SET_VELOCITY, new TwoDimVector(0, 0), 0);
    }
}
