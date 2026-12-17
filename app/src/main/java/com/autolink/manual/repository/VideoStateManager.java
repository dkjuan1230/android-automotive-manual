package com.autolink.manual.repository;

import com.autolink.manual.model.FunctionCard;

public class VideoStateManager {
    private static VideoStateManager instance;
    private int currentPosition;
    private FunctionCard functionCard;
    private int gearState;
    private int safetyMode;

    private VideoStateManager() {}

    public static synchronized VideoStateManager getInstance() {
        if (instance == null) {
            instance = new VideoStateManager();
        }
        return instance;
    }

    public int getCurrentPosition() {
        return currentPosition;
    }

    public void setCurrentPosition(int currentPosition) {
        this.currentPosition = currentPosition;
    }

    public FunctionCard getFunctionCard() {
        return functionCard;
    }

    public void setFunctionCard(FunctionCard functionCard) {
        this.functionCard = functionCard;
    }

    public int getGearState() {
        return gearState;
    }

    public void setGearState(int gearState) {
        this.gearState = gearState;
    }

    public int getSafetyMode() {
        return safetyMode;
    }

    public void setSafetyMode(int safetyMode) {
        this.safetyMode = safetyMode;
    }
}