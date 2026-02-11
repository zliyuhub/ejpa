package vip.efactory.ejpa.tenant.database;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.AbstractDataSourceBasedMultiTenantConnectionProviderImpl;
import vip.efactory.ejpa.tenant.identifier.TenantConstants;
import vip.efactory.ejpa.tenant.identifier.TenantHolder; // 🔥 导入租户上下文

import javax.sql.DataSource;

/**
 * 这个类是Hibernate框架拦截sql语句并在执行sql语句之前更换数据源提供的类
 * @author dusuanyun
 */
@Slf4j // 🔥 新增：加日志注解，方便排查
public class MultiTenantConnectionProviderImpl extends AbstractDataSourceBasedMultiTenantConnectionProviderImpl {

    @Override
    protected DataSource selectAnyDataSource() {
        // ========== 新增：优先从上下文拿租户ID，兜底用默认 ==========
        Long currentTenantId = TenantHolder.getTenantId();
        String tenantIdStr = currentTenantId.toString();

        log.info("===== Hibernate选择任意数据源 =====");
        log.info("从TenantHolder获取的租户ID: [{}], 默认租户ID: [{}]",
                tenantIdStr, TenantConstants.DEFAULT_TENANT_ID);

        // 优先用上下文的租户ID，而非固定默认0
        DataSource dataSource = TenantDataSourceProvider.getTenantDataSource(tenantIdStr);

        // 兜底：如果上下文获取失败，用默认租户
        if (dataSource == null) {
            log.warn("上下文租户数据源为空，使用默认租户[{}]的数据源", TenantConstants.DEFAULT_TENANT_ID);
            dataSource = TenantDataSourceProvider.getTenantDataSource(TenantConstants.DEFAULT_TENANT_ID.toString());
        }
        return dataSource;
    }

    @Override
    protected DataSource selectDataSource(Object tenantIdentifier) {
        // ========== 核心修改：优先用TenantHolder的租户ID，而非传入的旧值 ==========
        // 1. 从上下文获取当前租户ID（最终来源）
        Long currentTenantId = TenantHolder.getTenantId();
        String finalTenantId = currentTenantId.toString();

        // 2. 日志打印：对比传入的tenantIdentifier和上下文的租户ID
        log.info("===== Hibernate选择指定数据源 =====");
        log.info("传入的tenantIdentifier: [{}], 上下文TenantHolder的租户ID: [{}]",
                tenantIdentifier, finalTenantId);

        // 3. 兜底：如果上下文ID无效，用传入的（兼容旧逻辑）
        if (finalTenantId == null || finalTenantId.equals(TenantConstants.DEFAULT_TENANT_ID.toString())
                && tenantIdentifier != null && tenantIdentifier instanceof String) {
            finalTenantId = (String) tenantIdentifier;
            log.info("使用传入的tenantIdentifier作为最终租户ID: [{}]", finalTenantId);
        }

        // 4. 获取数据源（如果不存在，用默认）
        DataSource dataSource = TenantDataSourceProvider.getTenantDataSource(finalTenantId);
        if (dataSource == null) {
            log.warn("租户[{}]的数据源不存在，使用默认租户[{}]的数据源",
                    finalTenantId, TenantConstants.DEFAULT_TENANT_ID);
            dataSource = TenantDataSourceProvider.getTenantDataSource(TenantConstants.DEFAULT_TENANT_ID.toString());
        }
        return dataSource;
    }
}