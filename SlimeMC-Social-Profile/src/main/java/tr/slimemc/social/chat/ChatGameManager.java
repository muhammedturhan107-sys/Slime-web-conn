package tr.slimemc.social.chat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import tr.slimemc.social.data.SqliteStore;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class ChatGameManager {
    public record Question(String id, String category, String text, List<String> answers, String hint) {}
    private final JavaPlugin plugin;
    private final List<Question> questions = new ArrayList<>();
    private final Set<Integer> schedule;
    private Question active;
    private BukkitTask finishTask, clockTask;
    private String lastMinuteSlot = "";
    private boolean manuallyStopped;

    public ChatGameManager(JavaPlugin plugin, SqliteStore store) {
        this.plugin=plugin;
        this.schedule=new HashSet<>(plugin.getConfig().getIntegerList("chatgame.schedule-minutes"));
        loadQuestions();
    }

    private void loadQuestions() {
        File file = new File(plugin.getDataFolder(), plugin.getConfig().getString("chatgame.question-pool-file", "server-questions.yml"));
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (Map<?,?> row : yaml.getMapList("questions")) {
            Object rawId = row.containsKey("id") ? row.get("id") : UUID.randomUUID().toString();
            Object rawCategory = row.containsKey("category") ? row.get("category") : "SUNUCU";
            Object rawQuestion = row.containsKey("question") ? row.get("question") : "";
            Object rawHint = row.containsKey("hint") ? row.get("hint") : "";
            String id=String.valueOf(rawId);
            String category=String.valueOf(rawCategory);
            String question=String.valueOf(rawQuestion);
            String hint=String.valueOf(rawHint);
            Object raw=row.get("answers");
            List<String> answers=new ArrayList<>();
            if (raw instanceof List<?> list) for (Object a:list) answers.add(String.valueOf(a));
            if (!question.isBlank() && !hint.isBlank() && !answers.isEmpty()) questions.add(new Question(id,category,question,List.copyOf(answers),hint));
        }
    }

    public void startScheduler() {
        lastMinuteSlot=slot(LocalDateTime.now());
        clockTask=Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            LocalDateTime current=LocalDateTime.now();
            String key=slot(current);
            if (key.equals(lastMinuteSlot)) return;
            lastMinuteSlot=key;
            if (schedule.contains(current.getMinute()) && active==null && !manuallyStopped) startGame();
        }, 20L, 20L);
    }
    private String slot(LocalDateTime t) { return t.toLocalDate()+"-"+t.getHour()+"-"+t.getMinute(); }

    public boolean startGame() {
        if (active!=null || questions.isEmpty()) return false;
        active=questions.get(ThreadLocalRandom.current().nextInt(questions.size()));
        Component title=Component.text("[SlimeMC] ",NamedTextColor.DARK_GREEN).append(Component.text("Yeni ChatGame başladı!",NamedTextColor.GREEN));
        Component q=Component.text("[SlimeMC] Soru: ",NamedTextColor.DARK_GREEN).append(Component.text(active.text(),NamedTextColor.YELLOW));
        Component hint=Component.text("[İPUCU AL]",NamedTextColor.GREEN)
                .clickEvent(ClickEvent.runCommand("/ipucu"))
                .hoverEvent(HoverEvent.showText(Component.text("Günlük 5 ipucu hakkından birini kullan.")));
        for(Player p:Bukkit.getOnlinePlayers()) {
            p.sendMessage(title); p.sendMessage(q);
            p.sendMessage(Component.text("[SlimeMC] ",NamedTextColor.DARK_GREEN).append(hint));
        }
        int seconds=Math.max(5,plugin.getConfig().getInt("chatgame.duration-seconds",30));
        finishTask=Bukkit.getScheduler().runTaskLater(plugin, this::finishGame, seconds*20L);
        return true;
    }

    public boolean isActive() { return active!=null; }
    public String currentHint() { return active==null ? null : active.hint(); }
    public void tryAnswer(Player player, String message) {
        if (active==null) return;
        String normalized=normalize(message);
        if (active.answers().stream().map(this::normalize).anyMatch(normalized::equals)) {
            active=null;
            if(finishTask!=null) finishTask.cancel();
            Bukkit.broadcast(Component.text("[SlimeMC] ",NamedTextColor.DARK_GREEN)
                    .append(Component.text("TEBRİKLER! ",NamedTextColor.GREEN))
                    .append(Component.text(player.getName()+" yarışmayı kazandı!",NamedTextColor.YELLOW)));
        }
    }
    private String normalize(String s) { return s.trim().replaceAll("\\s+"," ").toLowerCase(Locale.forLanguageTag("tr-TR")); }
    private void finishGame() {
        if(active==null) return;
        String answer=active.answers().get(0); active=null;
        Bukkit.broadcast(Component.text("[SlimeMC] Yarışma sona erdi. Doğru cevap: "+answer,NamedTextColor.RED));
    }
    public void stopGame() { if(finishTask!=null) finishTask.cancel(); active=null; manuallyStopped=true; }
    public void allowScheduledGames() { manuallyStopped=false; }
    public void shutdown() { if(clockTask!=null)clockTask.cancel(); if(finishTask!=null)finishTask.cancel(); active=null; }
}