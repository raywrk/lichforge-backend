package wrathbrasil.infra.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = "wrathbrasil.repositories.characters", // Pacote exclusivo para repos de personagens
        entityManagerFactoryRef = "charactersEntityManagerFactory",
        transactionManagerRef = "charactersTransactionManager"
)
public class CharactersDbConfig {

    @Bean(name = "charactersDataSource")
    @ConfigurationProperties(prefix = "db2.datasource") // Prefixo diferente no application.properties
    public DataSource charactersDataSource() {
        return DataSourceBuilder.create().type(com.zaxxer.hikari.HikariDataSource.class).build();
    }

    @Bean(name = "charactersEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean charactersEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("charactersDataSource") DataSource dataSource) {
        return builder
                .dataSource(dataSource)
                .packages("wrathbrasil.domain.characters") // Entidade Character ficará aqui
                .persistenceUnit("characters")
                .build();
    }

    @Bean(name = "charactersTransactionManager")
    public PlatformTransactionManager charactersTransactionManager(
            @Qualifier("charactersEntityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}