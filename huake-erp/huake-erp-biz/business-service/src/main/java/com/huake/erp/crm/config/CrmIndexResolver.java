package com.huake.erp.crm.config;

import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Configuration
@Component("crmIndexResolver")
public class CrmIndexResolver {
    @Getter
    @Value("${huake.elasticsearch.prefix}")
    private String elasticPrefix;

    private static final String INDEX_PREFIX = "crm_customer_";

    public String resolveTemplateName(String templateName) {
        if (StringUtils.isNullOrEmpty(elasticPrefix)) {
            return templateName;
        }
        return elasticPrefix + "_" + templateName;
    }

    public String resolveIndexPatterns(String indexPatterns) {
        if (StringUtils.isNullOrEmpty(elasticPrefix)) {
            return indexPatterns;
        }
        return elasticPrefix + "_" + indexPatterns;
    }

    public String resolveIndexName(Long orgId) {
        if (Objects.isNull(orgId)) {
            throw new ServiceException(CustomerErrorCode.E26703);
        }
        if (StringUtils.isNullOrEmpty(elasticPrefix)) {
            return INDEX_PREFIX + orgId;
        }
        return elasticPrefix + "_" + INDEX_PREFIX + orgId;
    }
}
