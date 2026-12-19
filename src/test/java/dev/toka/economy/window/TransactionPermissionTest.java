package dev.toka.economy.window;

import cn.nukkit.Player;
import cn.nukkit.Server;
import dev.toka.economy.command.CommandLogic;
import dev.toka.economy.command.Names;
import dev.toka.economy.core.EconomyService;
import dev.toka.i18n.Messages;
import org.junit.Test;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class TransactionPermissionTest {
    private final WindowLogic.Review quote = new WindowLogic.Review(null, 100, 10, 110, 890, 100);

    @Test public void transferAndExchangeRequireCurrentPermission() throws Exception {
        try (Fixture f = new Fixture(quote)) {
            f.pay.invoke(f.windows, f.player, f.target, "Bob", "money", quote);
            f.exchange.invoke(f.windows, f.player, null, quote);
            verifyNoInteractions(f.logic);
            when(f.player.hasPermission("tokaEconomy.pay")).thenReturn(true);
            f.pay.invoke(f.windows, f.player, f.target, "Bob", "money", quote);
            verify(f.logic).payTo(any(), eq(f.target), eq("Bob"), eq(100L), eq("money"), any());
        }
    }

    @Test public void changedFeesAndRatesRequireANewConfirmation() throws Exception {
        try (Fixture f = new Fixture(new WindowLogic.Review(null, 100, 20, 120, 880, 100))) {
            when(f.player.hasPermission("tokaEconomy.pay")).thenReturn(true);
            f.pay.invoke(f.windows, f.player, f.target, "Bob", "money", quote);
            verifyNoInteractions(f.logic);
            when(f.player.hasPermission("tokaEconomy.exchange")).thenReturn(true);
            f.preview.set(new WindowLogic.Review(null, 100, 10, 110, 890, 101));
            f.exchange.invoke(f.windows, f.player, new WindowLogic.Pair("money", "coin", java.math.BigDecimal.ONE), quote);
            verifyNoInteractions(f.logic);
        }
    }

    @Test public void aBalanceChangeAloneDoesNotChangeTheTerms() {
        assertTrue(quote.sameTerms(new WindowLogic.Review(null, 100, 10, 110, 1890, 100)));
        assertFalse(quote.sameTerms(null));
    }

    private static class Fixture implements AutoCloseable {
        final Player player = mock(Player.class);
        final UUID target = UUID.randomUUID();
        final CommandLogic logic = mock(CommandLogic.class);
        final AtomicReference<WindowLogic.Review> preview;
        final org.mockito.MockedConstruction<WindowLogic> construction;
        final EconomyWindows windows;
        final Method pay, exchange;
        Fixture(WindowLogic.Review review) throws Exception {
            preview = new AtomicReference<>(review);
            construction = mockConstruction(WindowLogic.class, (mock, context) -> {
                when(mock.transfer(any(), any(), anyString(), anyString(), anyString())).thenAnswer(call -> preview.get());
                when(mock.exchange(any(), any(), anyString())).thenAnswer(call -> preview.get());
            });
            when(player.getUniqueId()).thenReturn(UUID.randomUUID()); when(player.getName()).thenReturn("Alice");
            Server server = mock(Server.class); when(server.getOnlinePlayers()).thenReturn(Map.of()); when(player.getServer()).thenReturn(server);
            Messages messages = new Messages(getClass().getClassLoader(), Files.createTempDirectory("economy-flow"), "zh-TW", ignored -> {});
            windows = new EconomyWindows(mock(EconomyService.class), logic, messages,
                    () -> WindowSettings.parse(Map.of("window-icons", false)), (p, lines) -> {}, mock(Names.class));
            pay = EconomyWindows.class.getDeclaredMethod("confirmTransfer", Player.class, UUID.class, String.class, String.class, WindowLogic.Review.class); pay.setAccessible(true);
            exchange = EconomyWindows.class.getDeclaredMethod("confirmExchange", Player.class, WindowLogic.Pair.class, WindowLogic.Review.class); exchange.setAccessible(true);
        }
        public void close() { construction.close(); }
    }
}
