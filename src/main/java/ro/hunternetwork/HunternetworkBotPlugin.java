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
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import javax.security.auth.login.LoginException;
import java.io.IOException;
import java.util.Objects;

public final class HunternetworkBotPlugin extends JavaPlugin {
    private JDA jda;
    private String guildId;
    private String allowedRoleId;
    private String restartCommand;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        String token = getConfig().getString("discord-token", "").trim();
        guildId = getConfig().getString("guild-id", "").trim();
        allowedRoleId = getConfig().getString("allowed-role-id", "").trim();
        restartCommand = getConfig().getString("restart-command", "stop").trim();

        if (token.isEmpty() || token.equalsIgnoreCase("PASTE_BOT_TOKEN_HERE")
                || guildId.isEmpty() || allowedRoleId.isEmpty()) {
            getLogger().severe("Configureaza discord-token, guild-id si allowed-role-id in config.yml.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            jda = JDABuilder.createDefault(token)
                    .addEventListeners(new ListenerAdapter() {
                        @Override
                        public void onReady(ReadyEvent event) {
                            registerDiscordCommands(event);
                        }

                        @Override
                        public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
                            handleSlashCommand(event);
                        }
                    })
                    .build();
            getLogger().info("HunternetworkBot se conecteaza la Discord...");
        } catch (LoginException | IllegalArgumentException exception) {
            getLogger().severe("Nu s-a putut porni conexiunea JDA: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }
    }

    private void registerDiscordCommands(ReadyEvent event) {
        var guild = event.getJDA().getGuildById(guildId);
        if (guild == null) {
            getLogger().severe("Botul nu gaseste guild-id-ul configurat. Verifica ID-ul si invita botul pe server.");
            return;
        }

        guild.updateCommands()
                .addCommands(
                        Commands.slash("start", "Verifica starea serverului Minecraft"),
                        Commands.slash("rest", "Reporneste serverul Minecraft"),
                        Commands.slash("stop", "Opreste serverul Minecraft")
                )
                .queue(
                        ignored -> getLogger().info("Comenzile /start, /rest si /stop au fost inregistrate."),
                        error -> getLogger().severe("Nu s-au putut inregistra comenzile Discord: " + error.getMessage())
                );
    }

    private void handleSlashCommand(SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || !Objects.equals(event.getGuild().getId(), guildId)) {
            event.reply("Aceasta comanda este disponibila doar pe serverul Discord configurat.")
                    .setEphemeral(true).queue();
            return;
        }

        Member member = event.getMember();
        boolean authorized = member != null && member.getRoles().stream()
                .map(Role::getId)
                .anyMatch(allowedRoleId::equals);

        if (!authorized) {
            event.reply("Nu ai permisiunea necesara. Este obligatoriu rolul autorizat.")
                    .setEphemeral(true).queue();
            return;
        }

        switch (event.getName()) {
            case "start" -> event.reply(
                    "Serverul Minecraft este deja pornit (botul ruleaza in pluginul instalat pe server). "
                            + "Daca serverul este oprit, pornirea trebuie facuta din panoul hostului sau printr-un script extern."
            ).setEphemeral(true).queue();

            case "rest" -> {
                if (restartCommand.isBlank()) {
                    event.reply("Comanda de restart nu este configurata. Se va opri serverul.")
                            .setEphemeral(true).queue();
                    Bukkit.getScheduler().runTask(this, Bukkit::shutdown);
                    return;
                }
                event.reply("Am trimis comanda de restart: `" + restartCommand + "`.")
                        .setEphemeral(true).queue();
                Bukkit.getScheduler().runTask(this, () -> {
                    ConsoleCommandSender console = Bukkit.getConsoleSender();
                    Bukkit.dispatchCommand(console, restartCommand);
                });
            }

            case "stop" -> {
                event.reply("Serverul Minecraft va fi oprit. Pornirea automata este dezactivata pentru aceasta oprire.")
                        .setEphemeral(true).queue();
                Bukkit.getScheduler().runTask(this, () -> {
                    try {
                        java.nio.file.Path marker = getDataFolder().toPath().resolve("stop-requested");
                        java.nio.file.Files.createDirectories(marker.getParent());
                        java.nio.file.Files.createFile(marker);
                    } catch (java.nio.file.FileAlreadyExistsException ignored) {
                        // Markerul exista deja.
                    } catch (IOException exception) {
                        getLogger().severe("Nu pot crea markerul de oprire: " + exception.getMessage());
                    }
                    Bukkit.shutdown();
                });
            }

            default -> event.reply("Comanda nu este recunoscuta.")
                    .setEphemeral(true).queue();
        }
    }
}
