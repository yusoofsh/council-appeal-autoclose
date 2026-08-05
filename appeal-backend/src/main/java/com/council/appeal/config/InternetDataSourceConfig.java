package com.council.appeal.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Internet database configuration (public-facing, raw appeals).
 */
@Configuration
@EnableJpaRepositories(
        basePackages = "com.council.appeal.internet.repository",
        entityManagerFactoryRef = "internetEntityManagerFactory",
        transactionManagerRef = "internetTransactionManager"
)
public class InternetDataSourceConfig {

    @Primary
    @Bean(name = "internetDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.internet")
    public DataSource internetDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Primary
    @Bean(name = "internetEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean internetEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("internetDataSource") DataSource dataSource) {
        Map<String, Object> props = new HashMap<>();
        props.put("hibernate.hbm2ddl.auto", "create-drop");
        props.put("hibernate.format_sql", "true");
        return builder
                .dataSource(dataSource)
                .packages("com.council.appeal.internet.entity")
                .persistenceUnit("internet")
                .properties(props)
                .build();
    }

    @Primary
    @Bean(name = "internetTransactionManager")
    public PlatformTransactionManager internetTransactionManager(
            @Qualifier("internetEntityManagerFactory") LocalContainerEntityManagerFactoryBean factory) {
        return new JpaTransactionManager(Objects.requireNonNull(factory.getObject()));
    }
}
