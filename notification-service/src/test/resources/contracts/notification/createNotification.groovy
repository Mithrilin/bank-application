package contracts.notification

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should create a notification and return it")

    request {
        method 'POST'
        url '/notifications'
        body([
                type   : "CASH_DEPOSIT",
                login  : "ivanov",
                message: "Account credited with 500 rubles"
        ])
        headers {
            contentType('application/json')
        }
    }

    response {
        status 200
        body([
                id       : $(anyNumber()),
                type     : "CASH_DEPOSIT",
                login    : "ivanov",
                message  : "Account credited with 500 rubles",
                createdAt: $(anyNonEmptyString())
        ])
        headers {
            contentType('application/json')
        }
    }
}