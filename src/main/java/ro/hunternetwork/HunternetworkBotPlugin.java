package ro.hunternetwork;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.EulerAngle;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Objects;

public final class HunternetworkBotPlugin extends JavaPlugin {
    private JDA jda;
    private String guildId;
    private String allowedRoleId;
    private String restartCommand;
    private NamespacedKey npcKey;
    private int danceTask = -1;
    private ArmorStand npc;
    private int danceStep = 0;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        npcKey = new NamespacedKey(this, "hunterbot_npc");
        startNpc();

        String token = getConfig().getString("discord-token", "").trim();
        guildId = getConfig().getString("guild-id", "").trim();
        allowedRoleId = getConfig().getString("allowed-role-id", "").trim();
        restartCommand = getConfig().getString("restart-command", "stop").trim();

        if (token.isEmpty() || token.equalsIgnoreCase("PASTE_BOT_TOKEN_HERE")
                || guildId.isEmpty() || guildId.equals("PASTE_GUILD_ID_HERE")
                || allowedRoleId.isEmpty() || allowedRoleId.equals("PASTE_ALLOWED_ROLE_ID_HERE")) {
            getLogger().warning("NPC-ul HunterBot functioneaza, dar Discord nu este configurat in config.yml.");
            return;
        }

        try {
            jda = JDABuilder.createDefault(token)
                    .addEventListeners(new ListenerAdapter() {
                        @Override public void onReady(ReadyEvent event) { registerDiscordCommands(event); }
                        @Override public void onSlashCommandInteraction(SlashCommandInteractionEvent event) { handleSlashCommand(event); }
                    }).build();
            getLogger().info("HunternetworkBot se conecteaza la Discord...");
        } catch (IllegalArgumentException exception) {
            getLogger().severe("Nu s-a putut porni conexiunea JDA: " + exception.getMessage());
        }
    }

    private void startNpc() {
        if (!getConfig().getBoolean("npc.enabled", true)) return;
        Bukkit.getScheduler().runTask(this, () -> {
            for (World world : Bukkit.getWorlds()) {
                for (ArmorStand stand : world.getEntitiesByClass(ArmorStand.class)) {
                    if (stand.getPersistentDataContainer().has(npcKey, PersistentDataType.BYTE)) stand.remove();
                }
            }

            String worldName = getConfig().getString("npc.world", "").trim();
            World world = worldName.isEmpty() ? Bukkit.getWorlds().get(0) : Bukkit.getWorld(worldName);
            if (world == null) {
                getLogger().severe("Lumea NPC-ului nu exista: " + worldName);
                return;
            }

            Location location;
            if (getConfig().getBoolean("npc.use-world-spawn", true)) {
                location = world.getSpawnLocation().clone().add(2.0, 0.0, 2.0);
            } else {
                location = new Location(world,
                        getConfig().getDouble("npc.x"), getConfig().getDouble("npc.y"),
                        getConfig().getDouble("npc.z"), (float) getConfig().getDouble("npc.yaw"), 0);
            }

            npc = world.spawn(location, ArmorStand.class, stand -> {
                stand.setCustomName(getConfig().getString("npc.name", "§b§lHunterBot"));
                stand.setCustomNameVisible(true);
                stand.setArms(true);
                stand.setBasePlate(false);
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSilent(true);
                stand.setPersistent(true);
                stand.setCanPickupItems(false);
                stand.getPersistentDataContainer().set(npcKey, PersistentDataType.BYTE, (byte) 1);
                stand.setRightArmPose(new EulerAngle(Math.toRadians(300), 0, Math.toRadians(20)));
                stand.setLeftArmPose(new EulerAngle(Math.toRadians(300), 0, Math.toRadians(-20)));
            });
            getLogger().info("HunterBot joined the game (NPC vizual, nu conexiune de player real).");
            danceTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(this, this::dance, 0L, 4L);
        });
    }

    private void dance() {
        if (npc == null || !npc.isValid()) return;
        double swing = Math.sin(danceStep * 0.45) * 1.15;
        double bounce = Math.abs(Math.sin(danceStep * 0.45)) * 0.10;
        Location loc = npc.getLocation();
        loc.setYaw(loc.getYaw() + 12.0f);
        loc.setY(loc.getY() + bounce);
        npc.teleport(loc);
        npc.setRightArmPose(new EulerAngle( Math.toRadians(285) + swing, 0, Math.toRadians(25)));
        npc.setLeftArmPose(new EulerAngle( Math.toRadians(285) - swing, 0, Math.toRadians(-25)));
        npc.setHeadPose(new EulerAngle(0, Math.sin(danceStep * 0.22) * 0.35, 0));
        danceStep++;
    }

    @Override public void onDisable() {
        if (danceTask != -1) Bukkit.getScheduler().cancelTask(danceTask);
        if (jda != null) { jda.shutdownNow(); jda = null; }
    }

    private void registerDiscordCommands(ReadyEvent event) {
        var guild = event.getJDA().getGuildById(guildId);
        if (guild == null) {
            getLogger().severe("Botul nu gaseste guild-id-ul configurat. Verifica ID-ul si invita botul pe server.");
            return;
        }
        guild.updateCommands().addCommands(
                Commands.slash("start", "Verifica starea serverului Minecraft"),
                Commands.slash("rest", "Reporneste serverul Minecraft"),
                Commands.slash("stop", "Opreste serverul Minecraft")
        ).queue(ignored -> getLogger().info("Comenzile Discord au fost inregistrate."),
                error -> getLogger().severe("Nu s-au putut inregistra comenzile Discord: " + error.getMessage()));
    }

    private void handleSlashCommand(SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || !Objects.equals(event.getGuild().getId(), guildId)) {
            event.reply("Aceasta comanda este disponibila doar pe serverul Discord configurat.").setEphemeral(true).queue(); return;
        }
        Member member = event.getMember();
        boolean authorized = member != null && member.getRoles().stream().map(Role::getId).anyMatch(allowedRoleId::equals);
        if (!authorized) { event.reply("Nu ai permisiunea necesara.").setEphemeral(true).queue(); return; }

        switch (event.getName()) {
            case "start" -> event.reply("Serverul Minecraft este deja pornit.").setEphemeral(true).queue();
            case "rest" -> {
                event.reply("Am trimis comanda: `" + restartCommand + "`.").setEphemeral(true).queue();
                Bukkit.getScheduler().runTask(this, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), restartCommand));
            }
            case "stop" -> {
                event.reply("Serverul Minecraft va fi oprit.").setEphemeral(true).queue();
                Bukkit.getScheduler().runTask(this, () -> {
                    try {
                        var marker = getDataFolder().toPath().resolve("stop-requested");
                        java.nio.file.Files.createDirectories(marker.getParent());
                        java.nio.file.Files.createFile(marker);
                    } catch (java.nio.file.FileAlreadyExistsException ignored) {
                    } catch (IOException exception) {
                        getLogger().severe("Nu pot crea markerul de oprire: " + exception.getMessage());
                    }
                    Bukkit.shutdown();
                });
            }
            default -> event.reply("Comanda nu este recunoscuta.").setEphemeral(true).queue();
        }
    }
}