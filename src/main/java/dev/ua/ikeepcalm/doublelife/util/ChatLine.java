package dev.ua.ikeepcalm.doublelife.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public enum ChatLine {

    FATE("fate", 0xD0A4FF, 0xD4C0F0),
    WARNING("warning", 0xFF8669, 0xFF8080),
    REWARD("reward", 0xFFCF72, 0xD4C0F0),
    INFO("info", 0x7EDDF9, 0xD4C0F0);

    public static final TextColor SUCCESS = TextColor.color(0x80FF80);

    private static final String LABEL = "Double Life";
    private static final Component ARROW = Component.text(" » ", TextColor.color(0x8B52B8));

    // Nexo swaps the literal <glyph:id> text for the icon at packet level
    private final Component icon;
    private final Component label;
    private final TextColor body;

    ChatLine(String kind, int label, int body) {
        this.icon = Component.text("<glyph:mysterria_chat_" + kind + ">", Style.style(NamedTextColor.WHITE, ShadowColor.none()));
        this.label = Component.text(LABEL, TextColor.color(label));
        this.body = TextColor.color(body);
    }

    public void send(CommandSender receiver, String text) {
        send(receiver, Component.text(text));
    }

    public void send(CommandSender receiver, Component text) {
        receiver.sendMessage(receiver instanceof Player ? line(text) : text);
    }

    private Component line(Component text) {
        TextComponent.Builder line = Component.text();
        if (Bukkit.getPluginManager().isPluginEnabled("Nexo")) line.append(icon, Component.space());
        return line.append(label, ARROW, text.colorIfAbsent(body)).build();
    }
}
