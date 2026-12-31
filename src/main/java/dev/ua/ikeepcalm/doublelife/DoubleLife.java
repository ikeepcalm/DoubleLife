package dev.ua.ikeepcalm.doublelife;

import dev.rollczi.litecommands.LiteCommands;
import dev.rollczi.litecommands.bukkit.LiteBukkitFactory;
import dev.rollczi.litecommands.message.LiteMessages;
import dev.ua.ikeepcalm.doublelife.api.DoubleLifeApi;
import dev.ua.ikeepcalm.doublelife.command.DoubleLifeCommand;
import dev.ua.ikeepcalm.doublelife.config.PluginConfig;
import dev.ua.ikeepcalm.doublelife.domain.service.SessionManager;
import dev.ua.ikeepcalm.doublelife.listener.ActivityListener;
import dev.ua.ikeepcalm.doublelife.listener.CommandInterceptor;
import dev.ua.ikeepcalm.doublelife.listener.PlayerJoinListener;
import dev.ua.ikeepcalm.doublelife.config.LangConfig;
import dev.ua.ikeepcalm.doublelife.domain.model.SessionData;
import dev.ua.ikeepcalm.doublelife.domain.model.PlayerState;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import dev.ua.ikeepcalm.doublelife.domain.service.HistoryService;
import dev.ua.ikeepcalm.doublelife.domain.service.OpGuardService;
import dev.ua.ikeepcalm.doublelife.util.ChatLine;
import dev.ua.ikeepcalm.doublelife.util.GeminiClient;
import dev.ua.ikeepcalm.doublelife.util.SessionReporter;
import dev.ua.ikeepcalm.doublelife.util.WebhookUtil;
import lombok.Getter;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.luckperms.api.LuckPerms;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

@Getter
public class DoubleLife extends JavaPlugin {

    @Getter
    private static DoubleLife instance;
    private PluginConfig pluginConfig;
    private LangConfig langConfig;
    private SessionManager sessionManager;
    private LuckPerms luckPerms;
    private WebhookUtil webhookUtil;
    private GeminiClient geminiClient;
    private SessionReporter sessionReporter;
    private OpGuardService opGuardService;
    private HistoryService historyService;
    private LiteCommands<CommandSender> liteCommands;
    private ActivityListener activityListener;

    @Override
    public void onEnable() {
        instance = this;
        
        // Register serializable classes for YAML
        ConfigurationSerialization.registerClass(SessionData.class);
        ConfigurationSerialization.registerClass(PlayerState.class);

        saveDefaultConfig();
        this.pluginConfig = new PluginConfig(this);
        this.langConfig = new LangConfig(this);

        if (!setupLuckPerms()) {
            getLogger().severe(langConfig.getMessage("status.luckperms-not-found"));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.sessionManager = new SessionManager(this);
        getServer().getServicesManager().register(DoubleLifeApi.class, sessionManager::hasActiveSession, this, ServicePriority.Normal);
        this.webhookUtil = new WebhookUtil(this);
        this.geminiClient = new GeminiClient(this);
        this.sessionReporter = new SessionReporter(this);
        this.opGuardService = new OpGuardService(this);
        this.historyService = new HistoryService(this);
        getServer().getScheduler().runTaskAsynchronously(this, () -> historyService.loadIndex(pluginConfig.getHistoryRetentionDays()));

        registerCommands();
        registerListeners();

        // Sweep for unauthorised operators every 20 ticks
        getServer().getScheduler().runTaskTimer(this,
                () -> opGuardService.checkAllOnlinePlayers(), 20L, 20L);

        getLogger().info(langConfig.getMessage("console.plugin-enabled"));
    }

    @Override
    public void onDisable() {
        if (sessionManager != null) {
            try {
                // Ends every session synchronously so the real inventory is restored before the server saves it.
                sessionManager.endAllSessions();
            } catch (Exception e) {
                getLogger().severe("Error during session cleanup: " + e.getMessage());
            }
        }

        if (liteCommands != null) {
            try {
                liteCommands.unregister();
            } catch (Exception e) {
                getLogger().severe("Error unregistering commands: " + e.getMessage());
            }
        }

        if (langConfig != null) {
            getLogger().info(langConfig.getMessage("console.plugin-disabled"));
        } else {
            getLogger().info("DoubleLife plugin disabled.");
        }
    }

    private boolean setupLuckPerms() {
        RegisteredServiceProvider<LuckPerms> provider = getServer().getServicesManager().getRegistration(LuckPerms.class);
        if (provider != null) {
            luckPerms = provider.getProvider();
            return true;
        }
        return false;
    }

    private void registerCommands() {
        this.liteCommands = LiteBukkitFactory.builder()
                .commands(new DoubleLifeCommand(this))
                .message(LiteMessages.MISSING_PERMISSIONS, (invocation, missing) -> langConfig.getMessage("messages.no-permission", invocation.sender()))
                .message(LiteMessages.INVALID_USAGE, (invocation, usage) -> langConfig.getMessage("messages.unknown-command", invocation.sender()))
                .result(String.class, (invocation, refusal, chain) -> ChatLine.WARNING.send(invocation.sender(),
                        LegacyComponentSerializer.legacyAmpersand().deserialize(refusal)))
                .build();
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(activityListener = new ActivityListener(this), this);
        getServer().getPluginManager().registerEvents(new CommandInterceptor(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
    }

    public void reload() {
        reloadConfig();
        this.pluginConfig = new PluginConfig(this);
        this.langConfig.reloadLanguages();
        getLogger().info(langConfig.getMessage("messages.reload-success"));
    }

}