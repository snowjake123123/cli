package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 导入批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Data
@TableName(value = "biz_import_batch_record")
@ApiModel(value = "BizImportBatchRecord", description = "导入批次")
public class BizImportBatchRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = -14479646988159122L;

    @TableId
    @ApiModelProperty(value = "ID")
    private Long recordId;

    @ApiModelProperty(value = "批次ID")
    private Long batchId;

    @ApiModelProperty(value = "业务ID")
    private Long billId;

}

