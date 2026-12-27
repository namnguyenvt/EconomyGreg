package dev.economygreg.menu;

import org.junit.Test;

import static org.junit.Assert.*;

public class StackPlanTest {

    @Test
    public void depositFromSplitStacks() {

        assertArrayEquals(

                new int[]{0, -1, 1},

                StackPlan.plan(
                        new int[]{20, -1, 45},
                        64,
                        64,
                        false
                )
        );
    }

    @Test
    public void fillsPartialStacksBeforeEmptySlots() {

        assertArrayEquals(

                new int[]{1, 64, -1, 64},

                StackPlan.plan(
                        new int[]{0, 4, -1, 61},
                        64,
                        64,
                        true
                )
        );
    }

    @Test
    public void fullInventoryDoesNotConsumeMoney() {

        int[] before = {
                64, -1, 63
        };

        assertThrows(
                IllegalArgumentException.class,

                () -> StackPlan.plan(
                        before,
                        64,
                        2,
                        true
                )
        );

        assertArrayEquals(
                new int[]{64, -1, 63},
                before
        );
    }

    @Test
    public void taggedStacksAreExcluded() {

        int[] before = {
                -1, 0, 9
        };

        assertThrows(
                IllegalArgumentException.class,

                () -> StackPlan.plan(
                        before,
                        64,
                        10,
                        false
                )
        );

        assertArrayEquals(
                new int[]{-1, 0, 9},
                before
        );
    }
}