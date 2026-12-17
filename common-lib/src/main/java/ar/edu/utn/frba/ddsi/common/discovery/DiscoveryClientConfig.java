package ar.edu.utn.frba.ddsi.common.discovery;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClients;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(
        name = "org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier")
@LoadBalancerClients(defaultConfiguration = FallbackLoadBalancerConfiguration.class)
public class DiscoveryClientConfig {}
