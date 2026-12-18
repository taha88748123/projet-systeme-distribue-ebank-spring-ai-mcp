package com.ebank.ebankservice.feign;

import com.ebank.ebankservice.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign vers customer-service.
 * Le nom "customer-service" est resolu par Eureka + Spring Cloud LoadBalancer.
 */
@FeignClient(name = "customer-service", path = "/api/customers")
public interface CustomerRestClient {

    @GetMapping("/{id}")
    Customer getCustomerById(@PathVariable("id") Long id);
}
