package dev.toka.economy.form;

import cn.nukkit.Player;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.form.window.FormWindow;
import dev.toka.economy.command.CommandLogic;
import dev.toka.economy.command.Names;
import dev.toka.economy.core.EconomyService;
import dev.toka.economy.window.AdminWindows;
import dev.toka.economy.window.WindowSettings;
import dev.toka.i18n.Messages;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import java.nio.file.Files;
import java.util.Map;
import java.util.function.Consumer;
import static org.mockito.Mockito.*;

public class AdminWindowPermissionTest {
    @Test public void reloadConfirmationRechecksRevokedPermission() throws Exception {
        Player player = mock(Player.class);
        when(player.hasPermission("tokaEconomy.admin")).thenReturn(true);
        @SuppressWarnings("unchecked") Consumer<Player> reloader = mock(Consumer.class);
        var messages = new Messages(getClass().getClassLoader(), Files.createTempDirectory("economy-ui"), "zh-TW", ignored -> {});
        var windows = new AdminWindows(mock(EconomyService.class), mock(CommandLogic.class), messages,
                () -> WindowSettings.parse(Map.of()), (p, lines) -> {}, mock(Names.class), reloader);
        var confirm = AdminWindows.class.getDeclaredMethod("confirmReload", Player.class);
        confirm.setAccessible(true);
        confirm.invoke(windows, player);
        var form = ArgumentCaptor.forClass(FormWindow.class);
        verify(player).showFormWindow(form.capture());
        when(player.hasPermission("tokaEconomy.admin")).thenReturn(false);
        form.getValue().setResponse("true");
        Registry.answer(new PlayerFormRespondedEvent(player, 1, form.getValue()));
        verifyNoInteractions(reloader);
        Registry.forget(player);
    }
}
