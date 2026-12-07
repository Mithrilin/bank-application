package contracts.account

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should credit amount from account")
    request {
        method 'POST'
        url '/accounts/petrov/credit'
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