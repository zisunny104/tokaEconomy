package dev.toka.economy;

import cn.nukkit.Player;
import dev.toka.economy.core.EconomyService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The entry for other plugins. Call it from the main thread; nothing here waits for the disk. Every change returns a
 * {@link Result} with a {@link Status}; while the economy is not running they all answer {@link Status#UNAVAILABLE}.
 * Currency codes are the lowercase codes of config.yml. Amounts are whole numbers.
 * Changes need an existing account (a player gets one when joining; {@link #createAccount} makes one).
 */
public final class Economy {
    private static volatile EconomyService service;
    private static volatile Players players;

    private Economy() {
    }

    static void install(EconomyService s, Players p) {
        service = s;
        players = p;
    }

    static void uninstall() {
        service = null;
        players = null;
    }

    /** @return true while the economy is running */
    public static boolean available() {
        return service != null;
    }

    // ---- accounts and names ---------------------------------------------------------------------------------------

    /** Makes the account with its starting balances, or just remembers the new name when it exists. */
    public static Result createAccount(UUID id, String name) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.createAccount(id, name);
    }

    public static boolean hasAccount(UUID id) {
        EconomyService s = service;
        return s != null && s.hasAccount(id);
    }

    /**
     * Name to account for an online player or a player who has an account. Never reads the disk. Use {@link #resolveAsync} to include players the server only knows from its player files.
     */
    public static Optional<UUID> resolve(String name) {
        Players p = players;
        return p == null ? Optional.empty() : p.resolveFast(name);
    }

    /** Like {@link #resolve} but also looks in the server's player files (off the main thread); calls back on the main thread. */
    public static void resolveAsync(String name, Consumer<Optional<UUID>> done) {
        Players p = players;
        if (p == null) {
            done.accept(Optional.empty());
        } else {
            p.resolve(name, done);
        }
    }

    /** A readable name for the account, or the start of the id when nobody knows it. */
    public static String nameOf(UUID id) {
        Players p = players;
        return p == null ? id.toString().substring(0, 8) : p.display(id);
    }

    // ---- reading --------------------------------------------------------------------------------------------------

    public static Result balance(UUID id, String currency) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.balance(id, currency);
    }

    public static Result balance(Player player, String currency) {
        return balance(player.getUniqueId(), currency);
    }

    /** OK when the balance is at least the amount, INSUFFICIENT_FUNDS when not. */
    public static Result has(UUID id, String currency, long amount) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.has(id, currency, amount);
    }

    public static Result has(Player player, String currency, long amount) {
        return has(player.getUniqueId(), currency, amount);
    }

    // ---- changing -------------------------------------------------------------------------------------------------

    public static Result deposit(UUID id, String currency, long amount, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.deposit(id, currency, amount, cause);
    }

    public static Result deposit(Player player, String currency, long amount, Cause cause) {
        return deposit(player.getUniqueId(), currency, amount, cause);
    }

    /**
     * Gives a reward at most once per player/source/operation ID, including retries after
     * restart. The future completes after the balance and receipt are persisted together.
     * Continuations may run off the main thread; schedule Nukkit operations yourself.
     */
    public static java.util.concurrent.CompletableFuture<Result> depositOnce(UUID id, String currency, long amount, Cause cause, String operationId) {
        EconomyService s = service;
        return s == null ? java.util.concurrent.CompletableFuture.completedFuture(Result.fail(Status.UNAVAILABLE))
                : s.depositOnce(id, currency, amount, cause, operationId);
    }

    public static Result withdraw(UUID id, String currency, long amount, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.withdraw(id, currency, amount, cause);
    }

    /** Completes after the balance and debit receipt are persisted atomically. Reuse the same operation ID on retry. */
    public static java.util.concurrent.CompletableFuture<Result> withdrawOnce(UUID id,String currency,long amount,Cause cause,String operationId){
        EconomyService s=service;return s==null?java.util.concurrent.CompletableFuture.completedFuture(Result.fail(Status.UNAVAILABLE)):s.withdrawOnce(id,currency,amount,cause,operationId);
    }

    /** Refunds the exact amount of a debit receipt at most once. No caller-supplied refund amount. */
    public static java.util.concurrent.CompletableFuture<Result> refundWithdrawalOnce(UUID id,Cause debitCause,String operationId,Cause refundCause){
        EconomyService s=service;return s==null?java.util.concurrent.CompletableFuture.completedFuture(Result.fail(Status.UNAVAILABLE)):s.refundWithdrawalOnce(id,debitCause,operationId,refundCause);
    }

    /**
     * Moves money from one account to another in a single durable write, at most once per source and operation ID, with no
     * fee. Reuse the same operation ID on retry. Both accounts must exist.
     */
    public static java.util.concurrent.CompletableFuture<Result> transferOnce(UUID from, UUID to, String currency, long amount, Cause cause, String operationId) {
        EconomyService s = service;
        return s == null ? java.util.concurrent.CompletableFuture.completedFuture(Result.fail(Status.UNAVAILABLE))
                : s.transferOnce(from, to, currency, amount, cause, operationId);
    }

    public static Result withdraw(Player player, String currency, long amount, Cause cause) {
        return withdraw(player.getUniqueId(), currency, amount, cause);
    }

    /** Sets the balance (0 or more). */
    public static Result set(UUID id, String currency, long amount, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.set(id, currency, amount, cause);
    }

    /** Player to player transfer: the sender pays the amount plus the fee, the receiver gets the amount. */
    public static Result transfer(UUID from, UUID to, String currency, long amount, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.transfer(from, to, currency, amount, cause);
    }

    public static Result transfer(Player from, Player to, String currency, long amount, Cause cause) {
        return transfer(from.getUniqueId(), to.getUniqueId(), currency, amount, cause);
    }

    /** What a transfer would cost, without doing it: the status and {@link Result#fee()}. */
    public static Result previewTransfer(UUID from, UUID to, String currency, long amount) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.previewTransfer(from, to, currency, amount);
    }

    /** Converts between two currencies by the configured rate, rounded down. */
    public static Result exchange(UUID id, String from, String to, long amount, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.exchange(id, from, to, amount, cause);
    }

    public static Result exchange(Player player, String from, String to, long amount, Cause cause) {
        return exchange(player.getUniqueId(), from, to, amount, cause);
    }

    /** What an exchange would give ({@link Result#received()}), without doing it. */
    public static Result previewExchange(UUID id, String from, String to, long amount) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.previewExchange(id, from, to, amount);
    }

    // ---- statistics ---------------------------------------------------------------------------------------------

    /** One ledger row seen from an account: {@code amount} is positive when the account received it and negative when it paid. */
    public record Movement(long time, String currency, long amount) {
    }

    /** The newest ledger rows of an account (newest first, at most {@code limit}, never more than 500); empty while the economy is not running. */
    public static List<Movement> movements(UUID id, int limit) {
        EconomyService s = service;
        if (s == null) return List.of();
        List<Movement> out = new java.util.ArrayList<>();
        for (var e : s.ledger(id, 1, Math.max(1, Math.min(500, limit))).entries()) {
            out.add(new Movement(e.time(), e.currency(), id.equals(e.from()) ? -e.amount() : e.amount()));
        }
        return out;
    }

    // ---- legacy names ---------------------------------------------------------------------------------------------

    /**
     * Stores the balances of a name from the old (name based) system until tokaProfiles says whose name it was, or an
     * administrator claims it; the balances are then added to that account (ledger reason {@code legacy-claim}). A name that is already stored (any case) is replaced, so an
     * import can run again. Amounts of 0 are left out. Fails with INVALID_NAME, UNKNOWN_CURRENCY or INVALID_AMOUNT (negative,
     * or nothing above 0). No ledger row is written until the name is claimed.
     */
    public static Result importLegacy(String name, Map<String, Long> balances, Cause cause) {
        EconomyService s = service;
        return s == null ? Result.fail(Status.UNAVAILABLE) : s.importLegacy(name, balances, cause);
    }

    /** How many legacy names still wait to be claimed (0 while the economy is not running). */
    public static int legacyCount() {
        EconomyService s = service;
        return s == null ? 0 : s.legacyCount();
    }

    // ---- currencies -----------------------------------------------------------------------------------------------

    /** The currency codes, in the order of config.yml. */
    public static List<String> currencies() {
        EconomyService s = service;
        return s == null ? List.of() : s.currencies();
    }

    /** The code of the main currency, or null while the economy is not running. */
    public static String primary() {
        EconomyService s = service;
        return s == null ? null : s.primary();
    }

    /** The amount with thousands separators, and with the symbol in front when asked. */
    public static String format(long amount, String currency, boolean withSymbol) {
        EconomyService s = service;
        return s == null ? dev.toka.i18n.NumberText.withCommas(amount) : s.format(amount, currency, withSymbol);
    }

    /** The currency name in the language; falls back to the default language, then the code. */
    public static String currencyName(String currency, String language) {
        EconomyService s = service;
        return s == null ? currency : s.currencyName(currency, language);
    }
}
