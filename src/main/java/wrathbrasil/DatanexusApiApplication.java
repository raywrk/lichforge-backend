package wrathbrasil;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class DatanexusApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(DatanexusApiApplication.class, args);
	}

}
