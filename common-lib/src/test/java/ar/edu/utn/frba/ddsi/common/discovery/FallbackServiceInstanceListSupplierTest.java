package ar.edu.utn.frba.ddsi.common.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.simple.SimpleDiscoveryClient;
import org.springframework.cloud.consul.discovery.ConsulDiscoveryClient;
import org.springframework.mock.env.MockEnvironment;

class FallbackServiceInstanceListSupplierTest {

    private static final String SERVICE_ID = "donaciones-service";

    @Test
    void usaConsulCuandoResponde() {
        ServiceInstance consulInstance = mock(ServiceInstance.class);
        var supplier = supplier(consul(List.of(consulInstance)), simple(List.of()));

        assertThat(supplier.get().blockFirst()).containsExactly(consulInstance);
    }

    @Test
    void caeASimpleSiConsulFalla() {
        ServiceInstance simpleInstance = mock(ServiceInstance.class);
        ConsulDiscoveryClient consul = mock(ConsulDiscoveryClient.class);
        when(consul.getInstances(SERVICE_ID)).thenThrow(new IllegalStateException("consul down"));
        var supplier = supplier(provider(consul), simple(List.of(simpleInstance)));

        assertThat(supplier.get().blockFirst()).containsExactly(simpleInstance);
    }

    @Test
    void caeASimpleSiConsulNoTieneInstancias() {
        ServiceInstance simpleInstance = mock(ServiceInstance.class);
        var supplier = supplier(consul(List.of()), simple(List.of(simpleInstance)));

        assertThat(supplier.get().blockFirst()).containsExactly(simpleInstance);
    }

    @Test
    void devuelveVacioSiNoHayFuentes() {
        var supplier = supplier(provider(null), provider(null));

        assertThat(supplier.get().blockFirst()).isEmpty();
    }

    private FallbackServiceInstanceListSupplier supplier(
            ObjectProvider<ConsulDiscoveryClient> consul,
            ObjectProvider<SimpleDiscoveryClient> simple) {
        var environment =
                new MockEnvironment().withProperty("loadbalancer.client.name", SERVICE_ID);
        return new FallbackServiceInstanceListSupplier(environment, consul, simple);
    }

    private ObjectProvider<ConsulDiscoveryClient> consul(List<ServiceInstance> instances) {
        ConsulDiscoveryClient client = mock(ConsulDiscoveryClient.class);
        when(client.getInstances(SERVICE_ID)).thenReturn(instances);
        return provider(client);
    }

    private ObjectProvider<SimpleDiscoveryClient> simple(List<ServiceInstance> instances) {
        SimpleDiscoveryClient client = mock(SimpleDiscoveryClient.class);
        when(client.getInstances(SERVICE_ID)).thenReturn(instances);
        return provider(client);
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T value) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(value);
        return provider;
    }
}
