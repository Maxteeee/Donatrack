package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

/**
 * Corre contra H2 real las consultas de filtrado del catálogo: el resto de los tests cortan en el
 * service o en el cliente HTTP y nunca llegan al JPQL.
 *
 * <p>El caso que importa es el nombre null, que es como pide el catálogo el panel de administración
 * y el select de nueva subcategoría. Sin la guarda {@code :nombre IS NULL} el CONCAT devuelve null,
 * el LIKE queda en unknown y la consulta no trae nada.
 */
@SpringJUnitConfig(CategoriasBusquedaPersistenciaTest.Config.class)
@Transactional
class CategoriasBusquedaPersistenciaTest {

    @PersistenceContext EntityManager em;
    @Autowired CategoriasRepository categorias;
    @Autowired SubcategoriasRepository subcategorias;

    private static final PageRequest PAGINA = PageRequest.of(0, 50, Sort.by("nombre"));

    @Test
    void sinFiltroTraeTodasLasCategorias() {
        cargarCatalogo();

        assertEquals(
                List.of("Alimentos", "Educación", "Higiene", "Ropa"),
                categorias.buscar(null, PAGINA).stream().map(Categoria::getNombre).toList());
    }

    @Test
    void elFiltroBuscaPorFragmentoSinDistinguirMayusculas() {
        cargarCatalogo();

        assertEquals(
                List.of("Alimentos"),
                categorias.buscar("ALI", PAGINA).stream().map(Categoria::getNombre).toList());
    }

    @Test
    void unFiltroSinCoincidenciasTraePaginaVacia() {
        cargarCatalogo();

        assertTrue(categorias.buscar("inexistente", PAGINA).isEmpty());
    }

    @Test
    void sinFiltroTraeTodasLasSubcategorias() {
        cargarCatalogo();

        assertEquals(
                List.of("Arroz", "Jabón", "Leche", "Remeras", "Útiles escolares"),
                subcategorias.buscar(null, null, PAGINA).stream()
                        .map(SubCategoria::getNombre)
                        .toList());
    }

    @Test
    void elFiltroDeSubcategoriasTambienRespetaElNombreNull() {
        cargarCatalogo();

        assertEquals(
                List.of("Arroz"),
                subcategorias.buscar("arro", null, PAGINA).stream()
                        .map(SubCategoria::getNombre)
                        .toList());
    }

    private void cargarCatalogo() {
        Categoria alimentos = persistir(new Categoria("Alimentos"));
        Categoria ropa = persistir(new Categoria("Ropa"));
        Categoria educacion = persistir(new Categoria("Educación"));
        Categoria higiene = persistir(new Categoria("Higiene"));

        em.persist(
                new SubCategoria("Arroz", alimentos, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS));
        em.persist(new SubCategoria("Leche", alimentos, TipoBien.PERECEDERO, UnidadMedida.LITROS));
        em.persist(new SubCategoria("Remeras", ropa, TipoBien.CON_ESTADO, UnidadMedida.UNIDADES));
        em.persist(
                new SubCategoria(
                        "Útiles escolares", educacion, TipoBien.SIMPLE, UnidadMedida.UNIDADES));
        em.persist(new SubCategoria("Jabón", higiene, TipoBien.SIMPLE, UnidadMedida.UNIDADES));

        em.flush();
        em.clear();
    }

    private Categoria persistir(Categoria categoria) {
        em.persist(categoria);
        return categoria;
    }

    @Configuration
    @EnableJpaRepositories(basePackageClasses = CategoriasRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:catalogo_busqueda;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
}
