package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.ContactoRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.ContactosLoteService;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringJUnitConfig(ContactosLoteServicePersistenciaTest.Config.class)
class ContactosLoteServicePersistenciaTest {
    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = ContactoRepository.class)
    @Import(ContactosLoteService.class)
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:lotesnotificaciones;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var f = new LocalContainerEntityManagerFactoryBean();
            f.setDataSource(ds);
            f.setPackagesToScan("ar.edu.utn.frba.ddsi.notificaciones.models.entities");
            f.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            f.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return f;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory f) {
            return new JpaTransactionManager(f);
        }
    }

    @Autowired ContactosLoteService service;
    @Autowired ContactoRepository repo;

    @Test
    void sincronizaPorIdentidadRepiteSinDuplicarYDetectaClaveIncompatible() {
        var a = new Lotes.Contacto("csv:a", 1L, "Ana", "ana@ejemplo.com");
        var b = new Lotes.Contacto("csv:b", 2L, "Bruno", "bruno@ejemplo.com");
        var r = service.sincronizar(List.of(a, b));
        assertTrue(r.stream().allMatch(Lotes.Resultado::exito));
        assertEquals(r, service.sincronizar(List.of(a, b)));
        assertEquals(2, repo.count());
        var error = new Lotes.Contacto(a.clave(), 99L, "Otro", "otro@ejemplo.com");
        var c = new Lotes.Contacto("csv:c", 3L, "Carla", "carla@ejemplo.com");
        var parcial = service.sincronizar(List.of(error, c));
        assertFalse(parcial.getFirst().exito());
        assertTrue(parcial.getLast().exito());
        assertEquals(3, repo.count());
        assertEquals(1L, repo.findByImportacionClave(a.clave()).orElseThrow().getDestinatarioId());
        assertFalse(
                service.sincronizar(
                                List.of(new Lotes.Contacto("csv:invalido", 4L, "", "sin-email")))
                        .getFirst()
                        .exito());
    }
}
