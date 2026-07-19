package com.dashboard.modules.games;

/**
 * Stored by name in the existing {@code game.platform} varchar column, the same
 * way {@link GameStatus} is. Adding a platform means adding a constant here and
 * a matching label/icon in the frontend's games types.
 */
public enum GamePlatform {
    SWITCH_2,
    PC,
    PS5,
    XBOX,
    QUEST_3
}
