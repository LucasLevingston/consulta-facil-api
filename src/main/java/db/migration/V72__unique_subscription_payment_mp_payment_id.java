package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Makes subscription_payments.mp_payment_id unique so one MercadoPago payment is recorded once.
 *
 * Existing rows are never changed or deleted. If the table already holds duplicate ids
 * (NULLs are ignored), a unique index would make this migration fail in production, so a plain
 * index is created instead and the duplicates are left for manual review.
 *
 * subscriptions.mp_payment_id is intentionally left alone: it can hold a preapproval id.
 */
public class V72__unique_subscription_payment_mp_payment_id extends BaseJavaMigration {

    static final String UNIQUE_INDEX = "uk_sub_payments_mp_payment_id";
    static final String PLAIN_INDEX = "idx_sub_payments_mp_payment_id";

    @Override
    public void migrate(Context context) throws Exception {
        apply(context.getConnection());
    }

    static void apply(Connection conn) throws Exception {
        try (Statement st = conn.createStatement()) {
            if (hasDuplicates(conn)) {
                st.execute("CREATE INDEX " + PLAIN_INDEX + " ON subscription_payments (mp_payment_id)");
            } else {
                st.execute("CREATE UNIQUE INDEX " + UNIQUE_INDEX + " ON subscription_payments (mp_payment_id)");
            }
        }
    }

    private static boolean hasDuplicates(Connection conn) throws Exception {
        String sql = "SELECT mp_payment_id FROM subscription_payments "
                + "WHERE mp_payment_id IS NOT NULL GROUP BY mp_payment_id HAVING COUNT(*) > 1";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next();
        }
    }
}
