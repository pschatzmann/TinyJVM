package java.sql;

// A batch of statements failed (java.sql.BatchUpdateException).
public class BatchUpdateException extends SQLException {
    private final int[] updateCounts;

    public BatchUpdateException() {
        this.updateCounts = null;
    }

    public BatchUpdateException(int[] updateCounts) {
        this.updateCounts = updateCounts;
    }

    public BatchUpdateException(String reason, int[] updateCounts) {
        super(reason);
        this.updateCounts = updateCounts;
    }

    public int[] getUpdateCounts() {
        return updateCounts == null ? null : updateCounts.clone();
    }
}
