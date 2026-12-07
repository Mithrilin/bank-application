package contracts.cash

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should process GET cash operation")

    request {
        method 'POST'
        url '/cash'
        headers {
            contentType('application/json')
        }
        body(
                action: "GET",
                amount: $(anyPositiveInt())
        )
    }

    response {
        status 200
        headers {
            contentType('application/json')
        }
        body(
                login: "ivanov",
                action: "GET",
                amount: $(anyPositiveInt()),
                message: $(anyNonEmptyString())
        )
    }
}