package vip.efactory.ejpa.tenant.identifier;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

@Slf4j
public class TenantHolderFilter implements Filter {

    // 标记key：避免同一请求重复执行
    private static final String FILTER_EXECUTED_MARK = "TENANT_FILTER_EXECUTED";

    @Override
    @SneakyThrows
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String uri = request.getRequestURI();

        // 1. 跳过/error等无需租户的路径
        if (uri.startsWith("/error") || uri.startsWith("/swagger") || uri.startsWith("/v3/api-docs")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. 核心：检查请求是否已处理过，避免重复执行
        if (request.getAttribute(FILTER_EXECUTED_MARK) != null) {
            filterChain.doFilter(request, response);
            return;
        }

        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        try {
            // 标记请求已处理
            request.setAttribute(FILTER_EXECUTED_MARK, true);

            // 3. 获取租户ID（原有逻辑）
            String tenantIdStr = request.getHeader(TenantConstants.TENANT_ID);
            if (StringUtils.hasText(tenantIdStr)) {
                try {
                    tenantId = Long.parseLong(tenantIdStr);
                } catch (NumberFormatException e) {
                    log.error("租户ID格式错误：{}", tenantIdStr, e);
                }
            }

            log.info("===== 租户过滤器执行 =====");
            log.info("请求URI: [{}], 设置租户ID: [{}]", uri, tenantId);
            TenantHolder.setTenantId(tenantId);

            // 4. 执行后续链（业务逻辑）
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            // 打印真实异常（关键！）
            log.error("租户过滤器执行后，业务层抛出异常", e);
            throw e;
        } finally {
            // 5. 清空租户ID
            TenantHolder.remove();
            log.info("请求[{}]结束，已清空租户ID", uri);
            // 移除标记（可选）
            request.removeAttribute(FILTER_EXECUTED_MARK);
        }
    }
}