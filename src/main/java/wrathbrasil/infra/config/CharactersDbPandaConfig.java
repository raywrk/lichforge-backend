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
        basePackages = "wrathbrasil.repositories.charactersPanda",
        entityManagerFactoryRef = "charactersPandaEntityManagerFactory",
        transactionManagerRef = "charactersPandaTransactionManager"
)
public class CharactersDbPandaConfig {

    @Bean(name = "charactersPandaDataSource")
    @ConfigurationProperties(prefix = "db5.datasource")
    public DataSource charactersPandaDataSource() {
        return DataSourceBuilder.create().type(com.zaxxer.hikari.HikariDataSource.class).build();
    }

    @Bean(name = "charactersPandaEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean charactersPandaEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("charactersPandaDataSource") DataSource dataSource) {
        return builder
                .dataSource(dataSource)
                .packages("wrathbrasil.domain.characters")
                .persistenceUnit("charactersPanda")
                .build();
    }

    @Bean(name = "charactersPandaTransactionManager")
    public PlatformTransactionManager charactersPandaTransactionManager(
            @Qualifier("charactersPandaEntityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
