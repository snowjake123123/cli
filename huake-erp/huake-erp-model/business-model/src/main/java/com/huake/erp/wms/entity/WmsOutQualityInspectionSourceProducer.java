package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 出库检验单源制单人表
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wms_out_quality_inspection_source_producer")
@ApiModel(value = "WmsOutQualityInspectionSourceProducer对象", description = "出库检验单源制单人表")
public class WmsOutQualityInspectionSourceProducer implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 出库检验单id
     */
    @ApiModelProperty(value = "出库检验单id")
    @TableField("inspection_id")
    private Long inspectionId;

    /**
     * 源制单人Id
     */
    @ApiModelProperty(value = "源制单人Id")
    @TableField("source_bill_user_id")
    private Long sourceBillUserId;

    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    @TableField("source_bill_user_name")
    private String sourceBillUserName;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
