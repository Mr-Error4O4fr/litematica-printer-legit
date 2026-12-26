package me.aleksilassila.litematica.printer.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The printer's settings without Litematica, built from vanilla widgets. */
public class SettingsScreen extends OptionsSubScreen {
    private static final String KEY = "litematica-printer.config.generic.";

    public SettingsScreen(@Nullable Screen lastScreen) {
        super(lastScreen, Minecraft.getInstance().options, Component.translatable("litematica-printer.screen.title"));
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void addOptions() {
        List<OptionInstance<?>> widgets = new java.util.ArrayList<>();
        for (Option<?> option : Settings.all()) {
            if (option == Settings.USE_LITEMATICA || option == Settings.USE_BUILDPRINT) {
                continue; // Litematica is not installed when this screen is used
            }
            if (option.def instanceof Boolean) {
                widgets.add(toggle((Option<Boolean>) option));
            } else if (option.def instanceof Integer) {
                widgets.add(slider((Option<Integer>) option));
            } else if (option.def instanceof Double) {
                widgets.add(decimalSlider((Option<Double>) option));
            }
        }
        list.addSmall(widgets.toArray(OptionInstance[]::new)); // two columns
        for (Option<?> option : Settings.all()) {
            if (option.def instanceof String) {
                Option<String> text = (Option<String>) option;
                field(option.name, text.get(), text::set);
            } else if (option.def instanceof List) {
                Option<List<String>> strings = (Option<List<String>>) option;
                field(option.name, String.join(", ", strings.get()), value -> strings.set(
                        Arrays.stream(value.split(",")).map(String::trim).filter(entry -> !entry.isEmpty()).toList()));
            }
        }
    }

    private static OptionInstance<Boolean> toggle(Option<Boolean> option) {
        return OptionInstance.createBoolean(KEY + "prettyName." + option.name,
                OptionInstance.cachedConstantTooltip(comment(option.name)), option.get(), option::set);
    }

    private static OptionInstance<Integer> slider(Option<Integer> option) {
        return new OptionInstance<>(KEY + "prettyName." + option.name,
                OptionInstance.cachedConstantTooltip(comment(option.name)),
                (caption, value) -> Component.translatable("options.generic_value", caption, value),
                new OptionInstance.IntRange((int) option.min, (int) option.max), option.get(), option::set);
    }

    /** Vanilla sliders count whole numbers: the slider holds the value in steps. */
    private static OptionInstance<Integer> decimalSlider(Option<Double> option) {
        double step = option.max - option.min > 50 ? 1.0 : 0.05;
        return new OptionInstance<>(KEY + "prettyName." + option.name,
                OptionInstance.cachedConstantTooltip(comment(option.name)),
                (caption, value) -> Component.translatable("options.generic_value", caption,
                        String.format(Locale.ROOT, step < 1 ? "%.2f" : "%.0f", value * step)),
                new OptionInstance.IntRange((int) Math.round(option.min / step), (int) Math.round(option.max / step)),
                (int) Math.round(option.get() / step), value -> option.set(Math.round(value * step * 100) / 100.0));
    }

    private void field(String name, String value, java.util.function.Consumer<String> setter) {
        Component label = Component.translatable(KEY + "prettyName." + name);
        list.addHeader(label);
        EditBox box = new EditBox(font, 0, 0, 310, 20, label);
        box.setMaxLength(4000);
        box.setValue(value);
        box.setResponder(setter);
        box.setTooltip(Tooltip.create(comment(name)));
        list.addBig(box);
    }

    private static Component comment(String name) {
        return Component.translatable(KEY + "comment." + name);
    }

    @Override
    public void removed() {
        super.removed();
        StandaloneConfig.save();
    }
}
