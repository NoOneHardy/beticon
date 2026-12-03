package ch.no1hardy.service.shared.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaNamesTest {
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void migrate() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "password"
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @Test
    @DisplayName("should name every foreign key fk_<table>_<column> and every unique key uk_<table>_<column>")
    void namesKeysAfterTableAndColumn() {
        List<String> misnamed = jdbcTemplate.queryForList("""
                select c.table_name || '.' || c.constraint_name
                from information_schema.table_constraints c
                join information_schema.key_column_usage k
                  on k.constraint_schema = c.constraint_schema and k.constraint_name = c.constraint_name
                where c.table_schema = 'public' and c.constraint_type in ('FOREIGN KEY', 'UNIQUE')
                group by c.table_name, c.constraint_name, c.constraint_type
                having c.constraint_name <> case c.constraint_type when 'UNIQUE' then 'uk_' else 'fk_' end
                    || c.table_name || '_' || listagg(k.column_name, '_') within group (order by k.ordinal_position)
                """, String.class);

        assertThat(misnamed).isEmpty();
    }

    @Test
    @DisplayName("should name every index after the key it backs")
    void namesIndexesAfterTheirKey() {
        List<String> misnamed = jdbcTemplate.queryForList(
                """
                        select i.table_name || '.' || i.index_name
                        from information_schema.indexes i
                        join information_schema.index_columns ic
                          on ic.index_schema = i.index_schema and ic.index_name = i.index_name
                        where i.table_schema = 'public' and i.index_type_name <> 'PRIMARY KEY'
                          and i.table_name <> 'flyway_schema_history'
                        group by i.table_name, i.index_name, i.index_type_name
                        having i.index_name <> case i.index_type_name when 'UNIQUE INDEX' then 'uk_' else 'fk_' end
                                || i.table_name || '_'
                                || listagg(ic.column_name, '_') within group (order by ic.ordinal_position)
                            or i.index_type_name <> 'UNIQUE INDEX' and not exists (
                                select 1 from information_schema.table_constraints c
                                where c.table_name = i.table_name and c.constraint_name = i.index_name
                                  and c.constraint_type = 'FOREIGN KEY'
                            )
                        """,
                String.class
        );

        assertThat(misnamed).isEmpty();
    }
}
