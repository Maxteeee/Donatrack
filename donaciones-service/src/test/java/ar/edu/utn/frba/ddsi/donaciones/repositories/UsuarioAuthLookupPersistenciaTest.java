package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base temporal y contexto de persistencia para la resolucion perfil-usuario: no arranca servicios,
 * seeders ni schedulers.
 */
@SpringJUnitConfig(UsuarioAuthLookupPersistenciaTest.Config.class)
@Transactional
class UsuarioAuthLookupPersistenciaTest {
    @PersistenceContext EntityManager em;
    @Autowired DonanteRepository donantes;
    @Autowired EntidadBeneficiariaRepository entidades;

    private int documentos = 20_000;

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonanteRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:usuario_auth_lookup;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            ds.setPassword("");
            ds.setMaximumPoolSize(4);
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan("ar.edu.utn.frba.ddsi.donaciones.models.entities");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }

    @Test
    void encuentraElDonanteHumanoPorSuUsuarioAuthId() {
        DonanteHumano humano = donanteHumano(101L);
        em.flush();
        em.clear();

        assertEquals(List.of(humano.getId()), ids(donantes.buscarPorUsuarioAuthId(101L)));
    }

    @Test
    void encuentraElDonanteJuridicoPorElUsuarioAuthIdDeUnRepresentante() {
        DonanteJuridico juridico = donanteJuridico(202L);
        em.flush();
        em.clear();

        assertEquals(List.of(juridico.getId()), ids(donantes.buscarPorUsuarioAuthId(202L)));
    }

    @Test
    void noConfundePerfilesDeOtroUsuarioAuthId() {
        donanteHumano(101L);
        donanteJuridico(202L);
        em.flush();
        em.clear();

        assertTrue(donantes.buscarPorUsuarioAuthId(999L).isEmpty());
    }

    @Test
    void encuentraLaEntidadPorElUsuarioAuthIdDeUnRepresentante() {
        EntidadBeneficiaria entidad = entidad(303L);
        em.flush();
        em.clear();

        assertEquals(
                List.of(entidad.getId()), idsEntidades(entidades.buscarPorUsuarioAuthId(303L)));
        assertTrue(entidades.buscarPorUsuarioAuthId(999L).isEmpty());
    }

    private List<Long> ids(List<Donante> donantesEncontrados) {
        return donantesEncontrados.stream().map(Donante::getId).toList();
    }

    private List<Long> idsEntidades(List<EntidadBeneficiaria> entidadesEncontradas) {
        return entidadesEncontradas.stream().map(EntidadBeneficiaria::getId).toList();
    }

    private DonanteHumano donanteHumano(Long usuarioAuthId) {
        DonanteHumano donante =
                new DonanteHumano(
                        List.of(
                                new MedioDeContacto(
                                        documentos + "@example.com", TipoMedio.EMAIL, true)),
                        TipoDocumento.DNI,
                        String.valueOf(documentos++),
                        "Donante",
                        "Prueba",
                        new FechaNacimiento(LocalDate.of(1990, 1, 1)),
                        Genero.MASCULINO,
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4));
        donante.setUsuarioAuthId(usuarioAuthId);
        em.persist(donante);
        return donante;
    }

    private DonanteJuridico donanteJuridico(Long usuarioAuthId) {
        Representante representante =
                representante(documentos++ + "@organizacion.org", usuarioAuthId);
        DonanteJuridico donante =
                new DonanteJuridico(
                        List.of(
                                new MedioDeContacto(
                                        documentos + "@organizacion.org", TipoMedio.EMAIL, true)),
                        TipoDocumento.CUIT,
                        String.valueOf(documentos++),
                        "Fundación Prueba",
                        new Rubro("Educación"),
                        TipoJuridico.ONG,
                        List.of(representante));
        em.persist(donante);
        return donante;
    }

    private EntidadBeneficiaria entidad(Long usuarioAuthId) {
        Representante representante = representante(documentos++ + "@entidad.org", usuarioAuthId);
        EntidadBeneficiaria entidad =
                new EntidadBeneficiaria(
                        "Comedor Prueba",
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4),
                        new MedioDeContacto("telefono@entidad.org", TipoMedio.EMAIL, true),
                        List.of(representante),
                        TipoEntidadBeneficiaria.COMEDOR);
        em.persist(entidad);
        return entidad;
    }

    private Representante representante(String email, Long usuarioAuthId) {
        Representante representante =
                new Representante(List.of(new MedioDeContacto(email, TipoMedio.EMAIL, true)));
        representante.setUsuarioAuthId(usuarioAuthId);
        return representante;
    }
}
