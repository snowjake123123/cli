package com.huake.erp.common.vo.resp;

import com.huake.erp.common.entity.BizBillMigrationRecord;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 跟进记录迁移单详情响应 VO
 * 继承迁移单实体，额外包含预计迁移记录数量
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RecordMigrationDetailRespVo", description = "跟进记录迁移单详情")
public class RecordMigrationDetailRespVo extends BizBillMigrationRecord {

    @ApiModelProperty("预计迁移记录数量（非精确值，迁移过程中可能有新增或删除）")
    private Integer estimatedCount;

    @ApiModelProperty("原对象名称 (如客户/供货商名称)")
    private String sourceObjName;

    @ApiModelProperty("原联系人名称")
    private String sourceContactName;

    @ApiModelProperty("目标对象名称 (如客户/供货商名称)")
    private String targetObjName;

    @ApiModelProperty("目标联系人名称")
    private String targetContactName;
}
