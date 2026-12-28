package dev.economygreg.economy;

import net.minecraft.nbt.CompoundTag;

import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.*;

public class TerronTest {

    private final UUID id = UUID.randomUUID();

    private CompoundTag account(long cents) {

        CompoundTag root = new CompoundTag();

        CompoundTag accounts = new CompoundTag();

        accounts.putLong(
                id.toString(),
                cents
        );

        root.putInt("Schema", 4);

        root.put("Accounts", accounts);

        return root;
    }

    @Test
    public void terronRoundTrip() {

        CompoundTag root = account(2255);

        CompoundTag bank = new CompoundTag();

        bank.putLongArray(
                id.toString(),
                new long[]{2000, 1000, 1500}
        );

        root.put("Bank", bank);

        for (int i = 0; i < 3; i++) {

            EconomyData data =
                    EconomyData.load(root);

            assertEquals(
                    2255,
                    data.balance(id)
            );

            var position = data.bank.get(id);

            assertEquals(2000, position.savings());

            assertEquals(1000, position.principal());

            assertEquals(1500, position.start());

            assertEquals(
                    1020,
                    position.due(49500)
            );

            root = data.save(
                    new CompoundTag()
            );

            assertEquals(
                    4,
                    root.getInt("Schema")
            );
        }
    }

    @Test
    public void rejectUnsupportedData() {

        for (int schema : new int[]{
                0, 1, 2, 3, 5
        }) {

            CompoundTag root = account(100);

            root.putInt("Schema", schema);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> EconomyData.load(root)
            );
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> EconomyData.load(account(-5))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> EconomyData.load(account(1))
        );
    }

    @Test
    public void exactAmounts() {

        assertThrows(
                ArithmeticException.class,
                () -> Terron.parse(
                        "99999999999999999.95"
                )
        );

        for (String input : new String[]{
                "-1",
                "0",
                "0.03",
                "0.001",
                "1e3",
                "3.15f"
        }) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> Terron.parse(input)
            );
        }

        assertEquals(
                1255,
                Terron.parse("12.55")
        );

        assertEquals(
                "Ŧ12.55",
                Terron.display(1255)
        );
    }

    @Test
    public void eachDenomination() {

        EconomyData data = EconomyData.load(
                account(0)
        );

        for (int value : Terron.denominations()) {

            data.cash(id, value, true);
        }

        assertEquals(
                18885,
                data.balance(id)
        );

        for (int value : Terron.denominations()) {

            data.cash(id, value, false);
        }

        assertEquals(
                0,
                data.balance(id)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> data.cash(id, 5, false)
        );
    }

    @Test
    public void courier() {

        EconomyData data = EconomyData.load(
                account(0)
        );

        data.cash(id, 2000, true);

        for (int value : new int[]{
                1000, 200, 50, 5
        }) {

            data.cash(id, value, false);
        }

        assertEquals(
                745,
                data.balance(id)
        );
    }

    @Test
    public void denominationIds() {

        String[] ids = {

                "terron_note_100",
                "terron_note_50",
                "terron_note_20",
                "terron_note_10",
                "terron_note_5",

                "terron_coin_2",
                "terron_coin_1",
                "terron_coin_50c",
                "terron_coin_20c",
                "terron_coin_10c",
                "terron_coin_5c"
        };

        assertEquals(
                ids.length,
                Terron.count()
        );

        for (int i = 0; i < ids.length; i++) {

            assertEquals(
                    ids[i],
                    Terron.item(
                            Terron.cents(i)
                    )
            );
        }
    }
}