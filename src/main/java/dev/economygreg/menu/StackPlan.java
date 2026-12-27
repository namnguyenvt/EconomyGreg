package dev.economygreg.menu;

/** Plan inventory operations without mutating any slots until all checks pass. */
final class StackPlan {
    // A negative count marks an unrelated or specially tagged stack.
    static int[] plan(int[] counts, int limit, int amount, boolean receive) {
        if (amount <= 0 || limit <= 0) throw new IllegalArgumentException("Invalid stack size");
        int[] after = counts.clone();
        for (int pass=0; pass < (receive ? 2 : 1); pass++) {
            for (int i=0; i<after.length && amount>0; i++) {
                int n = counts[i];
                if (n<0 || (pass==0 && n==0) || (pass==1 && n!=0)) continue;
                int move = Math.min(amount, receive ? Math.max(0,limit-n) : n);
                after[i] += receive ? move : -move;
                amount -= move;
            }
        }
        if (amount > 0)
            throw new IllegalArgumentException(receive ? "Free inventory space" : "Missing unmodified items");
        return after;
    }
}
