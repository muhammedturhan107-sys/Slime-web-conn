package tr.slimemc.social.chat;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ChatGameListener implements Listener {
    private final JavaPlugin plugin;
    private final ChatGameManager manager;
    public ChatGameListener(JavaPlugin plugin, ChatGameManager manager) { this.plugin=plugin; this.manager=manager; }
    @EventHandler public void onChat(AsyncPlayerChatEvent event) {
        String message=event.getMessage();
        if(message==null || message.isBlank()) return;
        var player=event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.tryAnswer(player, message));
    }
}