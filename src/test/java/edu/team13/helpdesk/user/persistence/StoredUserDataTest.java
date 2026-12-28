package edu.team13.helpdesk.user.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class StoredUserDataTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void passwordsAreStoredOnlyAsBcryptHashes() {
        List<String> stored = jdbc.queryForList("select password_hash from users", String.class);

        assertThat(stored).isNotEmpty().allSatisfy(value -> assertThat(value)
                .matches("\\$2[aby]\\$\\d{2}\\$.{53}")
                .doesNotContain("demo1234"));
    }

    @Test
    void userTableHoldsOnlyNecessaryPersonalData() {
        List<String> columns = jdbc.queryForList(
                "select lower(column_name) from information_schema.columns where lower(table_name) = 'users' "
                        + "and lower(table_schema) = 'public'", String.class);

        assertThat(columns).containsExactlyInAnyOrder("id", "name", "email", "password_hash", "role");
    }
}
