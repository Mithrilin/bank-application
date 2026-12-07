package contracts.account

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description("Should return list of other accounts")
    request {
        method 'GET'
        url '/accounts'
    }
    response {
        status 200
        headers {
            contentType('application/json')
        }
        body([
                [id: 2, login: "petrov", name: "Петров Пётр"],
                [id: 3, login: "sidorov", name: "Сидоров Сидор"]
        ])
    }
}