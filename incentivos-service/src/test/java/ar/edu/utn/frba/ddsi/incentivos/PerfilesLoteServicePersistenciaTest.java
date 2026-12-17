package ar.edu.utn.frba.ddsi.incentivos;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilesLoteService;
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

@SpringJUnitConfig(PerfilesLoteServicePersistenciaTest.Config.class)
class PerfilesLoteServicePersistenciaTest {
    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = PerfilRepository.class)
    @Import(PerfilesLoteService.class)
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:lotesincentivos;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var f = new LocalContainerEntityManagerFactoryBean();
            f.setDataSource(ds);
            f.setPackagesToScan("ar.edu.utn.frba.ddsi.incentivos.models.entities");
            f.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            f.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return f;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory f) {
            return new JpaTransactionManager(f);
        }

        @Bean
        ar.edu.utn.frba.ddsi.incentivos.services.CategoriaService categorias() {
            return org.mockito.Mockito.mock(
                    ar.edu.utn.frba.ddsi.incentivos.services.CategoriaService.class);
        }
    }

    @Autowired PerfilesLoteService service;
    @Autowired PerfilRepository repo;

    @Autowired ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaRepository categorias;
    @Autowired ar.edu.utn.frba.ddsi.incentivos.services.CategoriaService categoriaService;

    @Test
    void crearEsIdempotenteYUnaFilaInvalidaNoRevierteLasDemas() {
        var cat =
                categorias.save(
                        new ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria(
                                "Inicial",
                                null,
                                new java.util.ArrayList<>(
                                        List.of(
                                                new ar.edu.utn.frba.ddsi.incentivos.models.entities
                                                        .Mision(
                                                        "Primera",
                                                        "Primera misión",
                                                        1,
                                                        null,
                                                        null)))));
        org.mockito.Mockito.when(categoriaService.obtenerPrimerCategoria()).thenReturn(cat);
        var a = new Lotes.Perfil("csv:a", 1L, "Ana");
        var b = new Lotes.Perfil("csv:b", 2L, "Bruno");
        var r = service.crear(List.of(a, b));
        assertTrue(r.stream().allMatch(Lotes.Resultado::exito));
        assertEquals(r, service.crear(List.of(a, b)));
        assertEquals(2, repo.count());
        var incompatible = new Lotes.Perfil("csv:a", 99L, "Otra persona");
        var c = new Lotes.Perfil("csv:c", 3L, "Carla");
        var parcial = service.crear(List.of(incompatible, c));
        assertFalse(parcial.getFirst().exito());
        assertTrue(parcial.getLast().exito());
        assertEquals(3, repo.count());
        repo.save(new ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil(4L, cat, "Existente"));
        assertTrue(
                service.crear(List.of(new Lotes.Perfil("csv:d", 4L, "Existente")))
                        .getFirst()
                        .exito());
        assertEquals(4, repo.count());
        assertFalse(
                service.crear(List.of(new Lotes.Perfil("csv:invalido", 5L, "")))
                        .getFirst()
                        .exito());
    }
}
