package contracts.cash

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should process PUT cash operation")

    request {
        method 'POST'
        url '/cash'
        headers {
            contentType('application/json')
        }
        body(
                action: "PUT",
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
                action: "PUT",
                amount: $(anyPositiveInt()),
                message: $(anyNonEmptyString())
        )
    }
}