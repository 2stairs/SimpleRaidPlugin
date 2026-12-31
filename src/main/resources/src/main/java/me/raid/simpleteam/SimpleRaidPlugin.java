package me.raid.simpleteam;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SimpleRaidPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<UUID, String> playerTeams = new HashMap<>();

    @Override
    public void onEnable() {
        getCommand("team").setExecutor(this);
        getCommand("unteam").setExecutor(this);
        getCommand("top").setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("약탈 서버 필수 플러그인이 활성화되었습니다.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        if (cmd.equals("team")) {
            if (args.length != 1 || !args[0].contains(",")) {
                sender.sendMessage(ChatColor.RED + "사용법: /team (플레이어1),(플레이어2)");
                return true;
            }

            String[] names = args[0].split(",");
            if (names.length != 2) {
                sender.sendMessage(ChatColor.RED + "두 명의 플레이어 이름을 쉼표(,)로 구분해 입력해주세요.");
                return true;
            }

            Player p1 = Bukkit.getPlayerExact(names[0].trim());
            Player p2 = Bukkit.getPlayerExact(names[1].trim());

            if (p1 == null || p2 == null) {
                sender.sendMessage(ChatColor.RED + "두 플레이어 모두 서버에 접속 중이어야 합니다.");
                return true;
            }

            if (p1.equals(p2)) {
                sender.sendMessage(ChatColor.RED + "자기 자신과 팀을 맺을 수 없습니다.");
                return true;
            }

            createOrJoinTeam(p1, p2);
            Bukkit.broadcastMessage(ChatColor.GREEN + "[팀] " + ChatColor.WHITE + p1.getName() + "님과 " + p2.getName() + "님이 팀이 되었습니다!");
            return true;
        }

        if (cmd.equals("unteam")) {
            if (args.length != 1 || !args[0].contains(",")) {
                sender.sendMessage(ChatColor.RED + "사용법: /unteam (플레이어1),(플레이어2)");
                return true;
            }

            String[] names = args[0].split(",");
            if (names.length != 2) {
                sender.sendMessage(ChatColor.RED + "두 명의 플레이어 이름을 쉼표(,)로 구분해 입력해주세요.");
                return true;
            }

            Player p1 = Bukkit.getPlayerExact(names[0].trim());
            Player p2 = Bukkit.getPlayerExact(names[1].trim());

            if (p1 == null || p2 == null) {
                sender.sendMessage(ChatColor.RED + "두 플레이어 모두 서버에 접속 중이어야 합니다.");
                return true;
            }

            String team1 = playerTeams.get(p1.getUniqueId());
            String team2 = playerTeams.get(p2.getUniqueId());

            if (team1 == null || !team1.equals(team2)) {
                sender.sendMessage(ChatColor.RED + "두 플레이어는 같은 팀이 아닙니다.");
                return true;
            }

            removeTeamMember(p1);
            removeTeamMember(p2);
            Bukkit.broadcastMessage(ChatColor.YELLOW + "[팀] " + ChatColor.WHITE + p1.getName() + "님과 " + p2.getName() + "님의 팀이 해체되었습니다.");
            return true;
        }

        if (cmd.equals("top")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("플레이어만 사용할 수 있는 명령어입니다.");
                return true;
            }

            Player player = (Player) sender;
            Location loc = player.getLocation();
            World world = player.getWorld();

            if (world.getEnvironment() == World.Environment.NETHER) {
                player.sendMessage(ChatColor.RED + "네더에서는 /top 명령어를 사용할 수 없습니다.");
                return true;
            }

            int highestY = world.getHighestBlockYAt(loc);
            Location topLoc = new Location(world, loc.getX(), highestY + 1.0, loc.getZ(), loc.getYaw(), loc.getPitch());

            player.teleport(topLoc);
            player.sendMessage(ChatColor.AQUA + "지상으로 이동했습니다!");
            return true;
        }

        return false;
    }

    private void createOrJoinTeam(Player p1, Player p2) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String existingTeam = playerTeams.get(p1.getUniqueId());
        if (existingTeam == null) {
            existingTeam = playerTeams.get(p2.getUniqueId());
        }

        String teamName = (existingTeam != null) ? existingTeam : "raid_" + p1.getName();
        if (teamName.length() > 16) {
            teamName = teamName.substring(0, 16);
        }

        Team sbTeam = board.getTeam(teamName);
        if (sbTeam == null) {
            sbTeam = board.registerNewTeam(teamName);
            sbTeam.setColor(ChatColor.GREEN);
            sbTeam.setAllowFriendlyFire(false);
        }

        if (playerTeams.containsKey(p1.getUniqueId()) && !playerTeams.get(p1.getUniqueId()).equals(teamName)) {
            removeTeamMember(p1);
        }
        if (playerTeams.containsKey(p2.getUniqueId()) && !playerTeams.get(p2.getUniqueId()).equals(teamName)) {
            removeTeamMember(p2);
        }

        sbTeam.addEntry(p1.getName());
        sbTeam.addEntry(p2.getName());
        playerTeams.put(p1.getUniqueId(), teamName);
        playerTeams.put(p2.getUniqueId(), teamName);
    }

    private void removeTeamMember(Player player) {
        String teamName = playerTeams.remove(player.getUniqueId());
        if (teamName == null) return;

        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Team sbTeam = board.getTeam(teamName);
        if (sbTeam != null) {
            sbTeam.removeEntry(player.getName());
            if (sbTeam.getEntries().isEmpty()) {
                sbTeam.unregister();
            }
        }
    }

    @EventHandler
    public void onTeamDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player victim = (Player) event.getEntity();
        Player attacker = null;

        if (event.getDamager() instanceof Player) {
            attacker = (Player) event.getDamager();
        } else if (event.getDamager() instanceof Projectile) {
            Projectile proj = (Projectile) event.getDamager();
            if (proj.getShooter() instanceof Player) {
                attacker = (Player) proj.getShooter();
            }
        }

        if (attacker != null && !attacker.equals(victim)) {
            String t1 = playerTeams.get(attacker.getUniqueId());
            String t2 = playerTeams.get(victim.getUniqueId());
            if (t1 != null && t1.equals(t2)) {
                event.setCancelled(true);
            }
        }
    }
}
