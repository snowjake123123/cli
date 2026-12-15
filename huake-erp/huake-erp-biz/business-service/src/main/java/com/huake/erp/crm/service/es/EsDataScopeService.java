package com.huake.erp.crm.service.es;

import com.huake.erp.user.annotation.DataEsScope;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.springframework.stereotype.Service;

/**
 * 客户权限处理类
 *
 * @author heyangyang
 * @since 2024-05-30
 */
@Service
public class EsDataScopeService {

    @DataEsScope(builderName = "boolQueryBuilder", nestTable = "nestTable", tableColumn = "tableColumn")
    public void handleDataScope(BoolQueryBuilder boolQueryBuilder, String nestTable, String tableColumn) {

    }

}
