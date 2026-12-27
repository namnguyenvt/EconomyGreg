package dev.economygreg.economy;

import org.junit.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.*;

public class LedgerTest {

    private final Ledger book = new Ledger();

    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test
    public void loginDoesNotResetBalance() {

        assertTrue(book.open(a));

        assertEquals(0, book.balance(a));

        book.credit(a, 100);

        assertFalse(book.open(a));

        assertEquals(100, book.balance(a));
    }

    @Test
    public void accountsStaySeparate() {

        book.credit(a, 100);
        book.credit(b, 15);

        assertEquals(60, book.debit(a, 40));
        assertEquals(15, book.balance(b));
    }

    @Test
    public void exactWithdrawalWorks() {

        book.credit(a, 10);

        assertEquals(0, book.debit(a, 10));
    }

    @Test
    public void failedDebitIsAtomic() {

        book.credit(a, 5);

        assertThrows(
                IllegalArgumentException.class,
                () -> book.debit(a, 10)
        );

        assertEquals(5, book.balance(a));
    }

    @Test
    public void rejectsNonPositiveAmounts() {

        for (long value : new long[]{
                0, -1, Long.MIN_VALUE
        }) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> book.credit(a, value)
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> book.debit(a, value)
            );
        }

        assertTrue(book.snapshot().isEmpty());
    }

    @Test
    public void overflowLeavesBalanceUnchanged() {

        long maximum = Long.MAX_VALUE - 2;

        book.credit(a, maximum);

        assertThrows(
                ArithmeticException.class,
                () -> book.credit(a, 5)
        );

        assertEquals(maximum, book.balance(a));
    }

    @Test
    public void snapshotRestoresIndependentAccounts() {

        book.open(b);

        book.credit(a, 100);

        var saved = book.snapshot();

        book.debit(a, 40);

        assertEquals(
                Map.of(a, 100L, b, 0L),
                new Ledger(saved).snapshot()
        );
    }

    @Test
    public void rejectsNegativeSavedBalance() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Ledger(Map.of(a, -5L))
        );
    }
}