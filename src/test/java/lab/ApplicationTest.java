package lab;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class ApplicationTest {
    @Test void applicationStarts(ApplicationContext context) {
        assertNotNull(context.getBean(JavaVersionApplication.class));
    }
}
