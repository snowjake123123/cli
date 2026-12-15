package com.huake.erp.inter;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

@Service
@ComponentScan(basePackages = "com.huake.erp", useDefaultFilters = false, includeFilters = {
        @ComponentScan.Filter(type = FilterType.ANNOTATION, value = VersionErp.class)
})
public class ErpServiceFactory {
    @Resource
    private List<ErpBaseService> services;

    @PostConstruct
    public void init() {
    }

    public static String convertToTitleCase(String input) {
        StringBuilder sb = new StringBuilder();
        boolean capitalizeNext = true;

        for (int i = 0; i < input.length(); i++) {
            char c = input.toLowerCase().charAt(i);
            if (c == '_') {
                capitalizeNext = true;
            } else if (capitalizeNext) {
                sb.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public ErpBaseService getErpService(String tenantType) {
        // 根据租户类型选择不同的服务实现
        return services.stream()
                .filter(service -> service.getClass().getSimpleName().contains(convertToTitleCase(tenantType) + "VersionErpService"))
                .findFirst()
                .orElse(null);
    }
}
