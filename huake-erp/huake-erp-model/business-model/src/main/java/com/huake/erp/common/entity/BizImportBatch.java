package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 导入批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Data
@TableName(value = "biz_import_batch")
@ApiModel(value = "BizImportBatch", description = "导入批次")
public class BizImportBatch implements Serializable {

    @Serial
    private static final long serialVersionUID = -14479646988159122L;

    @TableId
    @ApiModelProperty(value = "批次ID")
    private Long batchId;

    @ApiModelProperty(value = "批次号")
    private String batchNo;

    @ApiModelProperty(value = "导入业务类型")
    private Integer billType;

    @ApiModelProperty(value = "导入数据量（实际导入成功的数据量；全剔除批次为0）")
    private Integer billCount;

    @ApiModelProperty(value = "导入时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "导入人ID")
    private Long createBy;

    @ApiModelProperty(value = "导入人名称")
    private String createByName;

    @ApiModelProperty(value = "是否删除")
    private Boolean deleteFlag;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}

