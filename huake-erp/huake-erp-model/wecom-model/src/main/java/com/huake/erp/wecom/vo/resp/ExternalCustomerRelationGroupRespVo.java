package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 企微客户指定档案类型的关联分组。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationGroupRespVo {

    @ApiModelProperty("档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER")
    private String archiveType;

    @ApiModelProperty("主关联，未设置时为空")
    private ExternalCustomerRelationRespVo primaryRelation;

    @ApiModelProperty("主关联档案联系人数量")
    private Long primaryAssociatedContactCount = 0L;

    @ApiModelProperty("普通关联列表")
    private List<ExternalCustomerRelationRespVo> normalRelations = new ArrayList<>();
}
