package wrathbrasil.infra.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder; // Import correto do Spring
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = "wrathbrasil.repositories.authPanda",
        entityManagerFactoryRef = "authPandaEntityManagerFactory",
        transactionManagerRef = "authPandaTransactionManager"
)
public class AuthDbPandaConfig {

    @Bean(name = "authPandaDataSource")
    @ConfigurationProperties(prefix = "db4.datasource")
    public DataSource authPandaDataSource() {
        return DataSourceBuilder.create().type(com.zaxxer.hikari.HikariDataSource.class).build();
    }

    @Bean(name = "authPandaEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean authPandaEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("authPandaDataSource") DataSource dataSource) {
        return builder
                .dataSource(dataSource)
                .packages("wrathbrasil.domain.authPanda")
                .persistenceUnit("authPanda")
                .build();
    }

    @Bean(name = "authPandaTransactionManager")
    public PlatformTransactionManager authPandaTransactionManager(
            @Qualifier("authPandaEntityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}