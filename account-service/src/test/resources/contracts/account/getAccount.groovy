package contracts.account

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should return current user account")
    request {
        method 'GET'
        url '/accounts/me'
    }
    response {
        status 200
        headers {
            contentType('application/json')
        }
        body(
                id: 1,
                login: "ivanov",
                name: "Иванов Иван",
                birthdate: "2001-01-01",
                balance: 100
        )
    }
}