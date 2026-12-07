package contracts.transfer

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should process money transfer")

    request {
        method 'POST'
        url '/transfer'
        headers {
            contentType('application/json')
        }
        body(
                recipientLogin: "petrov",
                amount: $(anyPositiveInt())
        )
    }

    response {
        status 200
        headers {
            contentType('application/json')
        }
        body(
                senderLogin: "ivanov",
                recipientLogin: "petrov",
                amount: $(anyPositiveInt()),
                message: $(anyNonEmptyString())
        )
    }
}