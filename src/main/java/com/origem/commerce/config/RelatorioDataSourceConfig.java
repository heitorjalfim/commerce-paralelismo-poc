package com.origem.commerce.config;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Map;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = "com.origem.commerce.relatorio.repository",
        entityManagerFactoryRef = "relatorioEntityManagerFactory",
        transactionManagerRef = "relatorioTransactionManager"
)
public class RelatorioDataSourceConfig {

    @Bean(name = "relatorioDataSource")
    public DataSource relatorioDataSource(Environment env) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(env.getRequiredProperty("relatorio.datasource.url"));
        ds.setUsername(env.getRequiredProperty("relatorio.datasource.username"));
        ds.setPassword(env.getProperty("relatorio.datasource.password", ""));
        ds.setDriverClassName(env.getRequiredProperty("relatorio.datasource.driver-class-name"));
        return ds;
    }

    @Bean(name = "relatorioEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean relatorioEntityManagerFactory(
            @Qualifier("relatorioDataSource") DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(dataSource);
        emf.setPackagesToScan("com.origem.commerce.relatorio.model");
        emf.setPersistenceUnitName("relatorio");
        emf.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        emf.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "update"));
        return emf;
    }

    @Bean(name = "relatorioTransactionManager")
    public PlatformTransactionManager relatorioTransactionManager(
            @Qualifier("relatorioEntityManagerFactory") EntityManagerFactory emf) {
        return new JpaTransactionManager(emf);
    }
}