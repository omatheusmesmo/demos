package dev.omatheusmesmo.demo.mutation;

import static io.restassured.RestAssured.given;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;

@QuarkusTest
class OrderResourceTest {

    @Test
    @TestSecurity(user = "ana", roles = "admin")
    void adminSeesTheOrders() {
        given().get("/orders").then().statusCode(200);
    }

    @Test
    void blankItemIsRejected() {
        given().body(" ").post("/orders").then().statusCode(400);
    }
}
