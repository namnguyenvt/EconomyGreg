package dev.economygreg.economy;

import org.junit.Test;

import java.util.Random;
import java.util.UUID;

import static org.junit.Assert.*;

public class SystemsTest {

    private final UUID a = UUID.randomUUID();

    private final UUID b = UUID.randomUUID();

    private final Ledger wallet = new Ledger();

    private final Bank bank = new Bank(wallet);

    private final Market market = new Market();

    @Test
    public void paymentsAreAtomic() {

        wallet.credit(a, 10);

        wallet.credit(b, Long.MAX_VALUE - 2);

        assertThrows(
                ArithmeticException.class,
                () -> wallet.pay(a, b, 5)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.pay(a, a, 5)
        );

        assertEquals(10, wallet.balance(a));

        wallet.debit(b, Long.MAX_VALUE - 2);

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.pay(a, b, 15)
        );

        assertEquals(0, wallet.balance(b));
    }

    @Test
    public void simulatedMultiplayerConservesMoney() {

        UUID[] players = new UUID[100];

        for (int i = 0; i < players.length; i++) {

            players[i] = new UUID(42, i);

            wallet.credit(players[i], 1000);
        }

        Random random = new Random(10);

        for (int i = 0; i < 100000; i++) {

            UUID from = players[random.nextInt(100)];

            UUID to = players[random.nextInt(100)];

            if (!from.equals(to)
                    && wallet.balance(from) >= 5) {

                wallet.pay(from, to, 5);
            }
        }

        long total = wallet.snapshot()
                .values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        assertEquals(100000L, total);
    }

    @Test
    public void securedLoanLocksCollateral() {

        wallet.credit(a, 300);

        bank.apply(a, "save", 300, 0);

        bank.apply(a, "borrow", 100, 0);

        bank.apply(a, "draw", 100, 0);

        assertThrows(
                IllegalArgumentException.class,
                () -> bank.apply(a, "draw", 5, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> bank.apply(a, "borrow", 5, 0)
        );

        assertEquals(
                105,
                bank.apply(a, "repay", 0, 48000)
        );

        assertEquals(95, wallet.balance(a));

        bank.apply(a, "draw", 200, 48000);

        assertEquals(295, wallet.balance(a));
    }

    @Test
    public void interestIsCappedAndRounded() {

        Bank.Position position =
                new Bank.Position(200, 50, 5);

        assertEquals(50, position.due(24004));

        assertEquals(55, position.due(24005));

        assertEquals(
                65,
                position.due(Long.MAX_VALUE)
        );
    }

    @Test
    public void repaymentFailureKeepsDebt() {

        wallet.credit(a, 200);

        bank.apply(a, "save", 200, 1);

        bank.apply(a, "borrow", 100, 1);

        assertThrows(
                IllegalArgumentException.class,

                () -> bank.apply(
                        a,
                        "repay",
                        0,
                        24001
                )
        );

        assertEquals(
                105,
                bank.get(a).due(24001)
        );

        assertEquals(100, wallet.balance(a));
    }

    @Test
    public void allQuotesMatchDesign() {

        int[] buy = {
                30, 80, 140, 480, 60,
                600, 900, 1800, 1050
        };

        int[] sell = {
                20, 55, 95, 335, 40,
                420, 630, 1260, 735
        };

        assertEquals(9, Market.GOODS.size());

        for (int i = 0; i < 9; i++) {

            int base = Market.GOODS.get(i).base();

            assertEquals(
                    buy[i],
                    Market.ask(base, 64)
            );

            assertEquals(
                    sell[i],
                    Market.bid(base, 63)
            );

            for (int stock = 1; stock <= 128; stock++) {

                assertTrue(
                        Market.ask(base, stock)
                                > Market.bid(base, stock - 1)
                );

                assertEquals(
                        0,
                        Market.ask(base, stock) % 5
                );

                assertEquals(
                        0,
                        Market.bid(base, stock - 1) % 5
                );
            }
        }
    }

    @Test
    public void copperWalkthroughAndStaleQuote() {

        Market.Good good = Market.GOODS.get(5);

        Market.Listing listing = market.get(good);

        assertThrows(
                IllegalArgumentException.class,

                () -> market.trade(
                        good,
                        wallet,
                        a,
                        listing.quote(good, false)
                )
        );

        listing.unlock(true);

        assertThrows(
                IllegalArgumentException.class,

                () -> market.trade(
                        good,
                        wallet,
                        a,
                        listing.quote(good, true)
                )
        );

        for (int i = 0; i < 63; i++) {

            market.trade(
                    good,
                    wallet,
                    a,
                    listing.quote(good, false)
            );
        }

        Market.Quote old =
                listing.quote(good, false);

        market.trade(good, wallet, b, old);

        assertEquals(420, wallet.balance(b));

        assertEquals(64, listing.stock());

        assertThrows(
                IllegalArgumentException.class,

                () -> market.trade(
                        good,
                        wallet,
                        b,
                        old
                )
        );

        assertEquals(420, wallet.balance(b));

        wallet.credit(b, 180);

        market.trade(
                good,
                wallet,
                b,
                listing.quote(good, true)
        );

        assertEquals(0, wallet.balance(b));

        assertEquals(63, listing.stock());
    }

    @Test
    public void capNetAndRestart() {

        Market.Good good = Market.GOODS.get(0);

        Market.Listing listing = market.get(good);

        listing.unlock(true);

        for (int i = 0; i < 128; i++) {

            market.trade(
                    good,
                    wallet,
                    a,
                    listing.quote(good, false)
            );
        }

        assertThrows(
                IllegalArgumentException.class,

                () -> market.trade(
                        good,
                        wallet,
                        a,
                        listing.quote(good, false)
                )
        );

        listing.limit(50);

        market.trade(
                good,
                wallet,
                a,
                listing.quote(good, true)
        );

        Market copy = new Market();

        copy.read(market.save());

        Market.Listing saved = copy.get(good);

        assertTrue(saved.unlocked());

        assertEquals(50, saved.cap());

        assertEquals(127, saved.stock());

        assertEquals(
                wallet.balance(a),
                saved.net(Market.week())
        );
    }

    @Test
    public void exactLoan() {

        wallet.credit(a, 2020);

        bank.apply(a, "save", 2000, 0);

        bank.apply(a, "borrow", 1000, 0);

        assertEquals(
                1020,
                bank.apply(a, "repay", 0, 48000)
        );

        bank.apply(a, "draw", 2000, 48000);

        assertEquals(2000, wallet.balance(a));
    }
}