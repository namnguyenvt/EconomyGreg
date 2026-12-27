package dev.economygreg.economy;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

final class Ledger {

    private final Map<UUID, Long> accounts = new HashMap<>();

    Ledger() {
    }

    Ledger(Map<UUID, Long> saved) {

        saved.forEach((id, balance) -> {

            if (balance < 0 || balance % 5 != 0) {
                throw new IllegalArgumentException(
                        "Invalid saved balance"
                );
            }

            accounts.put(
                    Objects.requireNonNull(id),
                    balance
            );
        });
    }

    boolean open(UUID id) {

        return accounts.putIfAbsent(
                Objects.requireNonNull(id),
                Terron.STARTING_BALANCE
        ) == null;
    }

    long balance(UUID id) {

        return accounts.getOrDefault(
                Objects.requireNonNull(id),
                0L
        );
    }

    long credit(UUID id, long amount) {

        Terron.validate(amount);

        long next = Math.addExact(
                balance(id),
                amount
        );

        accounts.put(id, next);

        return next;
    }

    long debit(UUID id, long amount) {

        Terron.validate(amount);

        long current = balance(id);

        if (amount > current) {
            throw new IllegalArgumentException(
                    "Insufficient funds"
            );
        }

        long next = current - amount;

        accounts.put(id, next);

        return next;
    }

    void pay(UUID from, UUID to, long amount) {

        Terron.validate(amount);

        if (from.equals(to)) {
            throw new IllegalArgumentException(
                    "You cannot pay yourself"
            );
        }

        long recipientBalance = Math.addExact(
                balance(to),
                amount
        );

        debit(from, amount);

        accounts.put(to, recipientBalance);
    }

    Map<UUID, Long> snapshot() {

        return Map.copyOf(accounts);
    }
}