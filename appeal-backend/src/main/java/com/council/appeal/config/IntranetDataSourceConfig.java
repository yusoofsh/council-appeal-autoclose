package com.council.appeal.config;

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

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Intranet database configuration (staff workflow).
 */
@Configuration
@EnableJpaRepositories(
        basePackages = "com.council.appeal.intranet.repository",
        entityManagerFactoryRef = "intranetEntityManagerFactory",
        transactionManagerRef = "intranetTransactionManager"
)
public class IntranetDataSourceConfig {

    @Bean(name = "intranetDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.intranet")
    public DataSource intranetDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Bean(name = "intranetEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean intranetEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("intranetDataSource") DataSource dataSource) {
        Map<String, Object> props = new HashMap<>();
        props.put("hibernate.hbm2ddl.auto", "create-drop");
        props.put("hibernate.format_sql", "true");
        return builder
                .dataSource(dataSource)
                .packages("com.council.appeal.intranet.entity")
                .persistenceUnit("intranet")
                .properties(props)
                .build();
    }

    @Bean(name = "intranetTransactionManager")
    public PlatformTransactionManager intranetTransactionManager(
            @Qualifier("intranetEntityManagerFactory") LocalContainerEntityManagerFactoryBean factory) {
        return new JpaTransactionManager(Objects.requireNonNull(factory.getObject()));
    }
}
