
package org.fzl.ebankservice.feign;

import org.fzl.ebankservice.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "customer-service")
public interface CustomerRestClient {

    @GetMapping("/internal/customers/{id}")
    Customer getCustomerById(
            @PathVariable("id") Long id,
            @RequestHeader("X-Internal-Token") String internalToken
    );
}
