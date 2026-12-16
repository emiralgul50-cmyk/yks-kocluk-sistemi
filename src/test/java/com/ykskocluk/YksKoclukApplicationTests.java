package com.ykskocluk;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={"server.address=127.0.0.1","spring.datasource.url=jdbc:h2:mem:smoke;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create"})
class YksKoclukApplicationTests {

	@Test
	void contextLoads() {
	}

    @org.springframework.boot.test.web.server.LocalServerPort int port;

    @Test void loginPage() throws Exception {
        try(var http=java.net.http.HttpClient.newHttpClient()){
            var req=java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://127.0.0.1:"+port+"/login")).build();
            var result=http.send(req,java.net.http.HttpResponse.BodyHandlers.ofString());
            org.junit.jupiter.api.Assertions.assertEquals(200,result.statusCode());
            org.junit.jupiter.api.Assertions.assertTrue(result.body().contains("_csrf"));
        }
	}

}
