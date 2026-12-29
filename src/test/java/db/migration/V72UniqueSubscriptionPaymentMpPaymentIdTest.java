package db.migration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class V72UniqueSubscriptionPaymentMpPaymentIdTest {

    private static final String URL = "jdbc:h2:mem:v72_migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    private Connection conn;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(URL);
        try (Statement st = conn.createStatement()) {
            st.execute("DROP ALL OBJECTS");
            st.execute("CREATE TABLE subscription_payments (id VARCHAR(36) PRIMARY KEY, mp_payment_id VARCHAR(255))");
        }
    }

    @AfterEach
    void tearDown() throws Exception {
        conn.close();
    }

    @Test
    void createsUniqueIndex_whenNoDuplicates_andRejectsSecondInsert() throws Exception {
        insert("p1", "mp-1");
        insert("p2", null);
        insert("p3", null);
        insert("p4", "mp-2");

        V72__unique_subscription_payment_mp_payment_id.apply(conn);

        assertThatThrownBy(() -> insert("p5", "mp-1")).isInstanceOf(SQLException.class);
        assertCount(4);
    }

    @Test
    void createsPlainIndex_whenDuplicatesExist_withoutDeletingRows() throws Exception {
        insert("p1", "mp-1");
        insert("p2", "mp-1");
        insert("p3", "mp-2");

        V72__unique_subscription_payment_mp_payment_id.apply(conn);

        insert("p4", "mp-2");
        assertCount(4);
    }

    private void insert(String id, String mpPaymentId) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("INSERT INTO subscription_payments (id, mp_payment_id) VALUES ('" + id + "', "
                    + (mpPaymentId == null ? "NULL" : "'" + mpPaymentId + "'") + ")");
        }
    }

    private void assertCount(int expected) throws SQLException {
        try (Statement st = conn.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM subscription_payments")) {
            rs.next();
            assertThat(rs.getInt(1)).isEqualTo(expected);
        }
    }
}
