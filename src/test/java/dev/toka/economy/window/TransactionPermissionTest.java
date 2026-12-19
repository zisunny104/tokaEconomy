package dev.toka.economy.window;

import cn.nukkit.Player;
import dev.toka.economy.command.CommandLogic;
import dev.toka.economy.command.Names;
import dev.toka.economy.core.EconomyService;
import dev.toka.i18n.Messages;
import org.junit.Test;
import java.lang.reflect.Method;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.mockito.AdditionalMatchers.aryEq;

public class TransactionPermissionTest {
    @Test public void transferAndExchangeRequireCurrentPermission() throws Exception {
        Player player = mock(Player.class);
        CommandLogic logic = mock(CommandLogic.class);
        var windows = new EconomyWindows(mock(EconomyService.class), logic, mock(Messages.class),
                () -> WindowSettings.parse(Map.of()), (p, lines) -> {}, mock(Names.class));
        Method pay = EconomyWindows.class.getDeclaredMethod("pay", Player.class, String.class, long.class, String.class);
        pay.setAccessible(true);
        pay.invoke(windows, player, "Bob", 100L, "coin");
        Method exchange = EconomyWindows.class.getDeclaredMethod("exchange", Player.class, WindowLogic.Pair.class, long.class);
        exchange.setAccessible(true);
        exchange.invoke(windows, player, null, 100L);
        verifyNoInteractions(logic);
        when(player.hasPermission("tokaEconomy.pay")).thenReturn(true);
        when(player.getName()).thenReturn("Alice");
        pay.invoke(windows, player, "Bob", 100L, "coin");
        verify(logic).pay(any(), aryEq(new String[]{"Bob", "100", "coin"}), any());
    }
}
