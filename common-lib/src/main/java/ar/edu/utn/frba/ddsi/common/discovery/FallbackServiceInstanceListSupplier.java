package ar.edu.utn.frba.ddsi.common.discovery;

import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.simple.SimpleDiscoveryClient;
import org.springframework.cloud.consul.discovery.ConsulDiscoveryClient;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.core.env.Environment;
import reactor.core.publisher.Flux;

public class FallbackServiceInstanceListSupplier implements ServiceInstanceListSupplier {

    private final String serviceId;
    private final ObjectProvider<ConsulDiscoveryClient> consul;
    private final ObjectProvider<SimpleDiscoveryClient> simple;

    public FallbackServiceInstanceListSupplier(
            Environment environment,
            ObjectProvider<ConsulDiscoveryClient> consul,
            ObjectProvider<SimpleDiscoveryClient> simple) {
        this.serviceId = LoadBalancerClientFactory.getName(environment);
        this.consul = consul;
        this.simple = simple;
    }

    @Override
    public String getServiceId() {
        return serviceId;
    }

    @Override
    public Flux<List<ServiceInstance>> get() {
        return Flux.defer(() -> Flux.just(resolve()));
    }

    private List<ServiceInstance> resolve() {
        List<ServiceInstance> instances = instancesFromConsul();
        if (!instances.isEmpty()) {
            return instances;
        }
        return instancesFromSimple();
    }

    private List<ServiceInstance> instancesFromConsul() {
        ConsulDiscoveryClient client = consul.getIfAvailable();
        if (client == null) {
            return List.of();
        }
        try {
            return client.getInstances(serviceId);
        } catch (RuntimeException ex) {
            return List.of();
        }
    }

    private List<ServiceInstance> instancesFromSimple() {
        SimpleDiscoveryClient client = simple.getIfAvailable();
        return client == null ? List.of() : client.getInstances(serviceId);
    }
}
