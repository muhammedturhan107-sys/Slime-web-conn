package tr.slimemc.social.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public final class ProfileCommand implements CommandExecutor {
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(sender instanceof Player p) p.sendMessage(Component.text("SlimeMC profil GUI'si sonraki geliştirme aşamasında etkinleştirilecek.",NamedTextColor.GREEN));
        else sender.sendMessage("Profil komutu oyuncular içindir.");
        return true;
    }
}
