package tr.slimemc.social.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import tr.slimemc.social.chat.ChatGameManager;
import tr.slimemc.social.data.SqliteStore;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

public final class HintCommand implements CommandExecutor {
    private final JavaPlugin plugin; private final SqliteStore store; private final ChatGameManager games;
    public HintCommand(JavaPlugin plugin, SqliteStore store, ChatGameManager games) { this.plugin=plugin; this.store=store; this.games=games; }
    private LocalDate today() { return LocalDate.now(ZoneId.of(plugin.getConfig().getString("hints.reset-timezone","Europe/Istanbul"))); }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(args.length>0 && args[0].equalsIgnoreCase("ver")) {
            if(!(sender instanceof Player p) || !p.isOp() || !p.hasPermission("slimemc.hints.grant")) { sender.sendMessage(Component.text("Bu komutu yalnızca OP kullanabilir.",NamedTextColor.RED)); return true; }
            if(args.length!=3) { sender.sendMessage(Component.text("Kullanım: /ipucu ver <oyuncu> <miktar>",NamedTextColor.RED)); return true; }
            Player target=Bukkit.getPlayerExact(args[1]);
            int parsedAmount;
            try { parsedAmount=Integer.parseInt(args[2]); } catch(NumberFormatException e) { parsedAmount=0; }
            final int amount=parsedAmount;
            if(target==null || amount<1 || amount>100000) { sender.sendMessage(Component.text("Çevrimiçi oyuncu ve 1-100000 arası miktar gir.",NamedTextColor.RED)); return true; }
            store.grantBonus(target.getUniqueId(),today(),amount).thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> {
                sender.sendMessage(Component.text(target.getName()+" oyuncusuna "+amount+" bonus ipucu verildi.",NamedTextColor.GREEN));
                target.sendMessage(Component.text("Sana "+amount+" bonus ipucu verildi!",NamedTextColor.GREEN));
            })).exceptionally(ex -> { plugin.getLogger().warning("Bonus ipucu verilemedi: "+ex.getMessage()); return null; });
            return true;
        }
        if(!(sender instanceof Player player)) { sender.sendMessage("Bu komut oyuncular içindir."); return true; }
        if(!games.isActive()) { player.sendMessage(Component.text("Şu anda aktif ChatGame yok.",NamedTextColor.YELLOW)); return true; }
        int limit=plugin.getConfig().getInt("hints.daily-limit",5);
        store.consumeHint(player.getUniqueId(),today(),limit).thenAccept(success -> Bukkit.getScheduler().runTask(plugin, () -> {
            if(!success) { player.sendMessage(Component.text("Bugünlük ipucu hakkın kalmadı.",NamedTextColor.RED)); return; }
            String hint=games.currentHint();
            if(hint==null) { player.sendMessage(Component.text("Yarışma sona erdi; ipucu kullanılamadı.",NamedTextColor.RED)); return; }
            player.sendMessage(Component.text("SlimeMC ipucu: "+hint,NamedTextColor.GREEN));
            store.getHintState(player.getUniqueId(),today()).thenAccept(state -> Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(Component.text("Günlük kalan: "+Math.max(0,limit-state.dailyUsed())+" | Bonus: "+state.bonus(),NamedTextColor.GRAY))));
        })).exceptionally(ex -> { plugin.getLogger().warning("İpucu kullanımı kaydedilemedi: "+ex.getMessage()); return null; });
        return true;
    }
}
