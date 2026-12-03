package model;

public interface ScriptedAction {
    boolean isSuccessExpected();
    StrategyOutput decideAction();

}
