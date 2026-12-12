package ec.edu.upse.prestamos;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PrestamosApplicationTests {

	@Test
	void contextLoads() {
	}

}
