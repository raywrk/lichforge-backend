package lichforge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class LichForgeApplication {

	public static void main(String[] args) {
		SpringApplication.run(LichForgeApplication.class, args);
	}

}
