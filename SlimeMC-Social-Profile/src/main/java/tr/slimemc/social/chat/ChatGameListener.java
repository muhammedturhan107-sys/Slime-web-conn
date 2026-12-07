package tr.slimemc.social.chat;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class ChatGameListener implements Listener {
    private final ChatGameManager manager;
    public ChatGameListener(ChatGameManager manager) { this.manager=manager; }
    @EventHandler public void onChat(AsyncPlayerChatEvent event) {
        String message=event.getMessage();
        if(message==null || message.isBlank()) return;
        org.bukkit.Bukkit.getScheduler().runTask(
                org.bukkit.Bukkit.getPluginManager().getPlugin("SlimeMCSocialProfile"),
                () -> manager.tryAnswer(event.getPlayer(), message));
    }
}
