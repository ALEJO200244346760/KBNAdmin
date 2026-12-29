package com.kbn_backend.kbn_backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// En Railway el MySQL arranca con un buffer de InnoDB grande y Railway cobra la RAM por minuto.
// Para los datos de KBN alcanza con 128 MB, así que lo achicamos al arrancar el backend.
@Component
public class MysqlMemoryConfig implements ApplicationRunner {

    private static final long BUFFER_POOL_BYTES = 128L * 1024 * 1024;

    private final JdbcTemplate jdbcTemplate;

    public MysqlMemoryConfig(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Solo en Railway: no tocar el MySQL local de desarrollo
        if (System.getenv("RAILWAY_ENVIRONMENT") == null) {
            return;
        }

        try {
            Long actual = jdbcTemplate.queryForObject("SELECT @@GLOBAL.innodb_buffer_pool_size", Long.class);
            if (actual == null || actual <= BUFFER_POOL_BYTES) {
                return;
            }

            try {
                // PERSIST lo guarda en el volumen y sobrevive a reinicios de MySQL
                jdbcTemplate.execute("SET PERSIST innodb_buffer_pool_size = " + BUFFER_POOL_BYTES);
            } catch (Exception e) {
                jdbcTemplate.execute("SET GLOBAL innodb_buffer_pool_size = " + BUFFER_POOL_BYTES);
            }
            System.out.println("✔ innodb_buffer_pool_size: " + actual / (1024 * 1024) + " MB -> 128 MB");
        } catch (Exception e) {
            System.out.println("No se pudo achicar innodb_buffer_pool_size: " + e.getMessage());
        }
    }
}
