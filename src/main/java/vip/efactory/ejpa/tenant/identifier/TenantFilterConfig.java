// 新建这个类，路径：vip.efactory.ejpa.tenant.identifier.TenantFilterConfig
package vip.efactory.ejpa.tenant.identifier;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

//@Configuration // 必须加这个注解，Spring才会识别
public class TenantFilterConfig {

    // 手动注册租户过滤器，优先级最高
    @Bean
    public FilterRegistrationBean<TenantHolderFilter> tenantHolderFilterRegistration() {
        FilterRegistrationBean<TenantHolderFilter> registrationBean = new FilterRegistrationBean<>();
        // 绑定我们的租户过滤器
        registrationBean.setFilter(new TenantHolderFilter());
        // 对所有请求生效（/* 表示拦截所有接口）
        registrationBean.addUrlPatterns("/*");
        // 优先级设为最高（比TokenFilter还先执行），确保先拿到租户ID
        registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        // 给过滤器起个名字，方便排查
        registrationBean.setName("TenantHolderFilter");
        return registrationBean;
    }
}