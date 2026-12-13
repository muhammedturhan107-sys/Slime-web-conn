package tr.slimemc.social.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.*;
import org.bukkit.plugin.java.JavaPlugin;
import tr.slimemc.social.chat.ChatGameManager;

public final class ChatGameCommand implements CommandExecutor {
    private final JavaPlugin plugin; private final ChatGameManager manager;
    public ChatGameCommand(JavaPlugin plugin, ChatGameManager manager) { this.plugin=plugin; this.manager=manager; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(args.length==0 || args[0].equalsIgnoreCase("stats")) {
            sender.sendMessage(Component.text("SlimeMC ChatGame: "+(manager.isActive()?"Aktif":"Beklemede"),NamedTextColor.GREEN)); return true;
        }
        if(!sender.hasPermission("slimemc.chatgame.manage")) { sender.sendMessage(Component.text("Yetkin yok.",NamedTextColor.RED)); return true; }
        switch(args[0].toLowerCase()) {
            case "start" -> sender.sendMessage(Component.text(manager.startGame()?"ChatGame başlatıldı.":"Başlatılamadı: aktif oyun veya soru yok.",NamedTextColor.GREEN));
            case "stop" -> { manager.stopGame(); sender.sendMessage(Component.text("ChatGame durduruldu.",NamedTextColor.YELLOW)); }
            case "reload" -> { plugin.reloadConfig(); sender.sendMessage(Component.text("Config yeniden yüklendi. Soru dosyası yeniden başlatmada yüklenecek.",NamedTextColor.YELLOW)); }
            default -> sender.sendMessage(Component.text("Kullanım: /chatgame [start|stop|reload|stats]",NamedTextColor.GRAY));
        }
        return true;
    }
}
