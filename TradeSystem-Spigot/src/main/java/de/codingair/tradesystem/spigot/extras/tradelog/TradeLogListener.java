package de.codingair.tradesystem.spigot.extras.tradelog;

import de.codingair.tradesystem.spigot.TradeSystem;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

public class TradeLogListener implements Listener {

    @EventHandler
    public void onTradeFinish(AsyncPlayerPreLoginEvent e) {
        TradeSystem.scheduler().runAsync(() ->{
            TradeLogService.registerOrUpdatePlayer(e.getUniqueId(), e.getName());
        });
    }
}
