package contracts.account

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should debit amount from account")
    request {
        method 'POST'
        url '/accounts/petrov/debit'
        headers {
            contentType('application/json')
        }
        body(
                amount: $(anyPositiveInt())
        )
    }
    response {
        status 200
    }
}