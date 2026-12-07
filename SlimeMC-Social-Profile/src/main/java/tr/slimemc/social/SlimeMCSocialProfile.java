package tr.slimemc.social;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import tr.slimemc.social.chat.ChatGameListener;
import tr.slimemc.social.chat.ChatGameManager;
import tr.slimemc.social.commands.ChatGameCommand;
import tr.slimemc.social.commands.HintCommand;
import tr.slimemc.social.commands.ProfileCommand;
import tr.slimemc.social.data.SqliteStore;

import java.io.File;

public final class SlimeMCSocialProfile extends JavaPlugin {
    private SqliteStore store;
    private ChatGameManager chatGames;

    @Override public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);
        saveResource("rewards.yml", false);
        saveResource("server-questions.yml", false);
        try {
            store = new SqliteStore(this, new File(getDataFolder(), getConfig().getString("database.file", "data.db")));
            chatGames = new ChatGameManager(this, store);
        } catch (Exception ex) {
            getLogger().severe("SQLite başlatılamadı: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(new ChatGameListener(this, chatGames), this);
        getCommand("ipucu").setExecutor(new HintCommand(this, store, chatGames));
        getCommand("chatgame").setExecutor(new ChatGameCommand(this, chatGames));
        getCommand("profile").setExecutor(new ProfileCommand());
        chatGames.startScheduler();
        getLogger().info("SlimeMC Social & Profile etkinleştirildi.");
    }

    @Override public void onDisable() {
        if (chatGames != null) chatGames.shutdown();
        if (store != null) store.close();
    }

    public ChatGameManager getChatGames() { return chatGames; }
}
