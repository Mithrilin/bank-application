package contracts.account

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should update current user account")
    request {
        method 'POST'
        url '/accounts/me'
        headers {
            contentType('application/json')
        }
        body(
                name: "Иванов Иван Иванович",
                birthdate: "2001-01-01"
        )
    }
    response {
        status 200
        headers {
            contentType('application/json')
        }
        body(
                id: 1,
                login: "ivanov",
                name: "Иванов Иван Иванович",
                birthdate: "2001-01-01",
                balance: 100
        )
    }
}