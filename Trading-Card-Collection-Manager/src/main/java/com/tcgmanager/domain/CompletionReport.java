package com.tcgmanager.domain;

/** How much of a set the user owns (FR-19). */
public class CompletionReport {
    private final int ownedCount;
    private final int totalCount;

    public CompletionReport(int ownedCount, int totalCount) {
        if (ownedCount < 0 || totalCount < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
        this.ownedCount = ownedCount;
        this.totalCount = totalCount;
    }

    public int getOwnedCount() { return ownedCount; }
    public int getTotalCount() { return totalCount; }

    /** 0 to 100. */
    public double percentComplete() {
        if (totalCount == 0) return 0.0;
        return Math.min(100.0, 100.0 * ownedCount / totalCount);
    }

    @Override public String toString() {
        return String.format("%d / %d (%.1f%%)", ownedCount, totalCount, percentComplete());
    }
}
