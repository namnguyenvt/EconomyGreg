package dev.economygreg.economy;

import net.minecraft.nbt.CompoundTag;

import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.*;

public class TerronTest {

    private final UUID id = UUID.randomUUID();

    private CompoundTag old(long credits, long cents) {

        CompoundTag root = new CompoundTag();

        CompoundTag wallet = new CompoundTag();
        CompoundTag aud = new CompoundTag();
        CompoundTag bank = new CompoundTag();

        root.putInt("Schema", 3);

        wallet.putLong(id.toString(), credits);

        aud.putLong(id.toString(), cents);

        bank.putLongArray(
                id.toString(),
                new long[]{200, 100, 1500}
        );

        root.put("Accounts", wallet);
        root.put("AudCents", aud);
        root.put("Bank", bank);

        return root;
    }

    @Test
    public void conversionTwice() {

        EconomyData data = EconomyData.load(
                old(100, 1255)
        );

        for (int i = 0; i < 3; i++) {

            assertEquals(
                    2255,
                    data.balance(id)
            );

            var position = data.bank.get(id);

            assertEquals(2000, position.savings());
            assertEquals(1000, position.principal());
            assertEquals(1500, position.start());
            assertEquals(1020, position.due(49500));

            CompoundTag saved =
                    data.save(new CompoundTag());

            assertFalse(saved.contains("AudCents"));

            data = EconomyData.load(saved);
        }
    }

    @Test
    public void invalidAndOverflow() {

        assertThrows(
                ArithmeticException.class,
                () -> EconomyData.load(
                        old(Long.MAX_VALUE, 0)
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> EconomyData.load(old(10, 1))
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

        assertEquals(1255, Terron.parse("12.55"));

        assertEquals("Ŧ12.55", Terron.display(1255));
    }

    @Test
    public void eachDenomination() {

        EconomyData data = EconomyData.load(
                old(0, 0)
        );

        for (int value : Terron.denominations()) {

            data.cash(id, value, true);
        }

        assertEquals(18885, data.balance(id));

        for (int value : Terron.denominations()) {

            data.cash(id, value, false);
        }

        assertEquals(0, data.balance(id));

        assertThrows(
                IllegalArgumentException.class,
                () -> data.cash(id, 5, false)
        );
    }

    @Test
    public void courier() {

        EconomyData data = EconomyData.load(
                old(0, 0)
        );

        data.cash(id, 2000, true);

        for (int value : new int[]{
                1000, 200, 50, 5
        }) {

            data.cash(id, value, false);
        }

        assertEquals(745, data.balance(id));
    }

    @Test
    public void oldPhysicalCash() {

        int value = 10;

        for (String metal : Terron.oldMetals()) {

            assertEquals(
                    value,
                    Terron.legacyValue(metal)
            );

            value *= 10;
        }

        for (int cents : Terron.denominations()) {

            String oldId = Terron.item(cents)
                    .replace("terron_", "aud_");

            assertEquals(
                    cents,
                    Terron.legacyValue(oldId)
            );
        }
    }
}