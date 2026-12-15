package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 电子报关单导入结果明细。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_import_detail")
public class FmsTaxRefundCustomsImportDetail extends BaseModel {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("异步导入任务ID")
    private Long importTaskId;

    @ApiModelProperty("来源文件ID")
    private Long sourceFileId;

    @ApiModelProperty("来源文件名")
    private String sourceFileName;

    @ApiModelProperty("来源文件哈希值")
    private String sourceFileHash;

    @ApiModelProperty("文件内报关单序号")
    private Integer sourceIndex;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("处理结果：1成功、2跳过、3失败、4匹配异常")
    private Integer resultStatus;

    @ApiModelProperty("处理结果机器码")
    private String resultCode;

    @ApiModelProperty("处理结果参数或审计说明")
    private String resultMessage;

    @ApiModelProperty("处理完成时间")
    private Date processedTime;
}
