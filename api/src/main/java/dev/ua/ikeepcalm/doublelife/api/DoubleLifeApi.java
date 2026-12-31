package dev.ua.ikeepcalm.doublelife.api;

import org.bukkit.entity.Player;

/** Registered in Bukkit's ServicesManager. Main thread only. */
public interface DoubleLifeApi {

    /** Whether the player is at work as staff, with another inventory and extra permissions. */
    boolean hasActiveSession(Player player);
}
