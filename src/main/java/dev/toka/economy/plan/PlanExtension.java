package dev.toka.economy.plan;

import com.djrapitops.plan.capability.CapabilityService;
import com.djrapitops.plan.extension.*;
import com.djrapitops.plan.extension.annotation.*;
import com.djrapitops.plan.extension.builder.ExtensionDataBuilder;
import com.djrapitops.plan.extension.icon.Color;
import com.djrapitops.plan.extension.icon.Family;
import com.djrapitops.plan.extension.icon.Icon;
import com.djrapitops.plan.extension.table.Table;
import dev.toka.economy.Result;
import dev.toka.economy.Status;
import dev.toka.economy.core.EconomyService;
import dev.toka.i18n.Messages;
import java.util.*;

/** Plan invokes providers in the background. Only thread-safe in-memory reads occur here. */
@PluginInfo(name = "tokaEconomy", iconName = "coins")
public final class PlanExtension implements DataExtension, AutoCloseable {
    private final EconomyService economy;
    private final Messages messages;
    private final PlanSettings settings;
    private volatile boolean active = true;
    private ExtensionService registered;

    public PlanExtension(EconomyService economy, Messages messages, PlanSettings settings) {
        this.economy = economy; this.messages = messages; this.settings = settings;
    }
    public boolean register() {
        if (!CapabilityService.getInstance().hasCapability("DATA_EXTENSION_BUILDER_API")) return false;
        ExtensionService service = ExtensionService.getInstance();
        if (service.register(this).isEmpty()) return false;
        registered = service;
        return true;
    }
    @Override public CallEvents[] callExtensionMethodsOn() {
        return new CallEvents[]{CallEvents.PLAYER_JOIN, CallEvents.PLAYER_LEAVE, CallEvents.PLAYER_PERIODICAL,
                CallEvents.SERVER_EXTENSION_REGISTER, CallEvents.SERVER_PERIODICAL};
    }
    public record Snapshot(boolean account, Map<String, Long> balances) {
        public Snapshot { balances = Map.copyOf(balances); }
    }
    public Snapshot snapshot(UUID player) {
        if (!active) throw new NotReadyException();
        boolean exists = economy.hasAccount(player);
        Map<String, Long> balances = new TreeMap<>();
        if (exists) for (String code : settings.balances()) {
            Result result = economy.balance(player, code);
            if (result.status() == Status.OK) balances.put(code, result.balance());
        }
        return new Snapshot(exists, balances);
    }
    @DataBuilderProvider public ExtensionDataBuilder player(UUID player) {
        Snapshot snapshot = snapshot(player);
        ExtensionDataBuilder builder = newExtensionDataBuilder();
        if (settings.account()) builder.addValue(Boolean.class,
                builder.valueBuilder(messages.text("plan.account")).icon("wallet", Family.SOLID, Color.GREEN)
                        .priority(90).buildBoolean(snapshot.account()));
        snapshot.balances().forEach((code, value) -> builder.addValue(Long.class,
                builder.valueBuilder(messages.text("plan.balance", name(code))).icon("coins", Family.SOLID, Color.AMBER)
                        .priority(100).showInPlayerTable().buildNumber(value)));
        return builder;
    }
    private String name(String code) {
        return economy.currencyName(code, "zh-TW").replaceAll("§.", "");
    }
    /** Totals and the richest accounts of one currency. */
    public record Holder(String name, long balance) { }
    public record Money(long total, int holders, List<Holder> richest) { }
    public Money money(String code) {
        if (!active) throw new NotReadyException();
        var all = economy.top(code, 1, 1_000_000).entries();
        long total = 0;
        for (var rank : all) total += rank.balance();
        return new Money(total, all.size(),
                all.stream().limit(10).map(rank -> new Holder(rank.name(), rank.balance())).toList());
    }
    @DataBuilderProvider public ExtensionDataBuilder server() {
        ExtensionDataBuilder builder = newExtensionDataBuilder();
        int order = 100;
        for (String code : new TreeSet<>(settings.balances())) {
            if (!settings.totals() && !settings.top()) break;
            Money money = money(code);
            String currency = name(code);
            if (settings.totals()) {
                builder.addValue(Long.class, builder.valueBuilder(messages.text("plan.total", currency))
                        .icon("sack-dollar", Family.SOLID, Color.AMBER).priority(order--).buildNumber(money.total()));
                builder.addValue(Long.class, builder.valueBuilder(messages.text("plan.holders", currency))
                        .icon("users", Family.SOLID, Color.BLUE).priority(order--).buildNumber((long) money.holders()));
                builder.addValue(Long.class, builder.valueBuilder(messages.text("plan.average", currency))
                        .icon("scale-balanced", Family.SOLID, Color.TEAL).priority(order--)
                        .buildNumber(money.holders() == 0 ? 0 : money.total() / money.holders()));
            }
            if (settings.top() && !money.richest().isEmpty()) {
                Table.Factory table = Table.builder()
                        .columnOne(messages.text("plan.column.player"), Icon.called("user").build())
                        .columnTwo(currency, Icon.called("coins").build());
                for (Holder holder : money.richest()) table.addRow(holder.name(), holder.balance());
                builder.addTable("top_" + code, table.build(), Color.AMBER);
            }
        }
        return builder;
    }
    @Override public void close() {
        active = false;
        if (registered != null) { registered.unregister(this); registered = null; }
    }
}
