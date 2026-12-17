package ar.edu.utn.frba.ddsi.common.discovery;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.discovery.simple.SimpleDiscoveryClient;
import org.springframework.cloud.consul.discovery.ConsulDiscoveryClient;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class FallbackLoadBalancerConfiguration {

    @Bean
    public ServiceInstanceListSupplier serviceInstanceListSupplier(
            ConfigurableApplicationContext context,
            Environment environment,
            ObjectProvider<ConsulDiscoveryClient> consul,
            ObjectProvider<SimpleDiscoveryClient> simple) {
        return ServiceInstanceListSupplier.builder()
                .withBase(new FallbackServiceInstanceListSupplier(environment, consul, simple))
                .withCaching()
                .build(context);
    }
}
