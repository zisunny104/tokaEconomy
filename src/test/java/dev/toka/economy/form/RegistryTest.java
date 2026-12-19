package dev.toka.economy.form;

import cn.nukkit.Player;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.form.window.FormWindowSimple;
import org.junit.After;
import org.junit.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

public class RegistryTest {
    

    @Test public void anotherPlayerCannotConsumeAnAnswer() {
        Player owner = mock(Player.class), other = mock(Player.class);
        var window = new FormWindowSimple("title", "body");
        var calls = new AtomicInteger();
        Registry.show(owner, window, (p, event) -> calls.incrementAndGet());
        Registry.answer(new PlayerFormRespondedEvent(other, 1, window));
        assertEquals(0, calls.get());
        Registry.answer(new PlayerFormRespondedEvent(owner, 1, window));
        Registry.answer(new PlayerFormRespondedEvent(owner, 1, window));
        assertEquals(1, calls.get());
    }

    @Test public void leavingRemovesOnlyThatPlayersWindows() {
        Player owner = mock(Player.class), other = mock(Player.class);
        var first = new FormWindowSimple("first", "");
        var second = new FormWindowSimple("second", "");
        var calls = new AtomicInteger();
        Registry.show(owner, first, (p, event) -> calls.incrementAndGet());
        Registry.show(other, second, (p, event) -> calls.incrementAndGet());
        Registry.forget(owner);
        Registry.answer(new PlayerFormRespondedEvent(owner, 1, first));
        Registry.answer(new PlayerFormRespondedEvent(other, 1, second));
        assertEquals(1, calls.get());
    }

    @Test public void aNewWindowInvalidatesTheOldCallback() {
        Player player = mock(Player.class);
        var old = new FormWindowSimple("old", "");
        var current = new FormWindowSimple("current", "");
        var calls = new AtomicInteger();
        Registry.show(player, old, (p, event) -> calls.addAndGet(10));
        Registry.show(player, current, (p, event) -> calls.incrementAndGet());
        Registry.answer(new PlayerFormRespondedEvent(player, 1, old));
        Registry.answer(new PlayerFormRespondedEvent(player, 2, current));
        assertEquals(1, calls.get());
    }

    @Test public void aRejectedWindowPreservesTheVisibleWindowsCallback() {
        Player player = mock(Player.class);
        when(player.showFormWindow(any())).thenReturn(1, -1);
        var visible = new FormWindowSimple("visible", "");
        var rejected = new FormWindowSimple("rejected", "");
        var calls = new AtomicInteger();
        Registry.show(player, visible, (p, event) -> calls.incrementAndGet());
        Registry.show(player, rejected, (p, event) -> calls.addAndGet(10));
        Registry.answer(new PlayerFormRespondedEvent(player, 2, rejected));
        Registry.answer(new PlayerFormRespondedEvent(player, 1, visible));
        assertEquals(1, calls.get());
    }
}
