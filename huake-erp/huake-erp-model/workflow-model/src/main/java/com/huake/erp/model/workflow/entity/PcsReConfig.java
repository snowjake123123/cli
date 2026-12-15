package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单据流程审核开关(PcsReConfig)表实体类
 *
 * @author wangkai
 * @since 2023-08-30
 */
@Data
@TableName(value = "pcs_re_config")
@ApiModel(value = "PcsReConfig", description = "单据流程审核开关")
public class PcsReConfig implements Serializable {
    @Serial
    private static final long serialVersionUID = 408003924973495207L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "系统单据ID")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    @TableField(exist = false)
    private String billName;

    @ApiModelProperty("所属单据编码")
    @TableField(exist = false)
    private String billCode;
    
    @ApiModelProperty(value = "是否开启审核 1是 0否")
    private Boolean isApproveEnable;

    @ApiModelProperty(value = "公司ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}

