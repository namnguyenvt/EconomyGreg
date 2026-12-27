package dev.economygreg.economy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import java.util.UUID;

import static org.junit.Assert.*;

public class EconomyDataTest {

    @Test
    public void compressedNbtRoundTripAndDirtyFlag()
            throws IOException {

        CompoundTag empty = new CompoundTag();

        empty.putInt("Schema", 1);

        empty.put(
                "Accounts",
                new CompoundTag()
        );

        EconomyData data = EconomyData.load(empty);

        UUID id = UUID.randomUUID();

        data.open(id);

        assertTrue(data.isDirty());

        data.setDirty(false);

        data.adjust(id, 100, true);

        assertTrue(data.isDirty());

        data.adjust(id, 40, false);

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        NbtIo.writeCompressed(
                data.save(new CompoundTag()),
                output
        );

        EconomyData restored = EconomyData.load(

                NbtIo.readCompressed(
                        new ByteArrayInputStream(
                                output.toByteArray()
                        )
                )
        );

        restored.open(id);

        assertEquals(60, restored.balance(id));

        assertFalse(restored.isDirty());

        assertThrows(
                IllegalArgumentException.class,
                () -> restored.adjust(id, 65, false)
        );

        assertFalse(restored.isDirty());
    }
}