package dev.economygreg.economy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class Bank {

    static final long DAY = 24000L;

    record Position(
            long savings,
            long principal,
            long start
    ) {

        Position {

            if (savings < 0
                    || principal < 0
                    || savings % 5 != 0
                    || principal % 5 != 0
                    || principal > savings / 2
                    || start < 0) {

                throw new IllegalArgumentException(
                        "Invalid bank position"
                );
            }
        }

        long due(long now) {

            long elapsed = Math.max(now, start) - start;

            long days = Math.min(
                    30,
                    elapsed / DAY
            );

            // Calculate 1% simple interest per day.
            // Round cumulative interest up to 5 cents.
            long interest = 5 * (
                    (principal / 500) * days
                            + (principal % 500 * days + 499) / 500
            );

            return principal + interest;
        }
    }

    private static final Position EMPTY =
            new Position(0, 0, 0);

    final Map<UUID, Position> positions =
            new HashMap<>();

    private final Ledger wallet;

    Bank(Ledger wallet) {
        this.wallet = wallet;
    }

    Position get(UUID id) {

        return positions.getOrDefault(id, EMPTY);
    }

    long apply(
            UUID id,
            String action,
            long amount,
            long now
    ) {

        Position position = get(id);

        long savings = position.savings();
        long principal = position.principal();
        long start = position.start();

        if (!"repay".equals(action)) {
            Terron.validate(amount);
        }

        switch (action) {

            case "save" -> {

                savings = Math.addExact(
                        savings,
                        amount
                );

                wallet.debit(id, amount);
            }

            case "draw" -> {

                long available = savings - principal * 2;

                if (amount > available) {
                    throw new IllegalArgumentException(
                            "Insufficient unlocked savings"
                    );
                }

                wallet.credit(id, amount);

                savings -= amount;
            }

            case "borrow" -> {

                if (principal != 0) {
                    throw new IllegalArgumentException(
                            "You already have an active loan"
                    );
                }

                if (amount > savings / 2 || now < 0) {
                    throw new IllegalArgumentException(
                            "Maximum loan is half your savings"
                    );
                }

                wallet.credit(id, amount);

                principal = amount;
                start = now;
            }

            case "repay" -> {

                if (principal == 0) {
                    throw new IllegalArgumentException(
                            "No outstanding loan"
                    );
                }

                amount = position.due(now);

                wallet.debit(id, amount);

                principal = 0;
                start = 0;
            }

            default -> throw new IllegalArgumentException(
                    "Unknown banking action"
            );
        }

        positions.put(
                id,
                new Position(
                        savings,
                        principal,
                        start
                )
        );

        return amount;
    }
}