package com.huake.erp.fms.workbench.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 退税操作记录。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_operation_log")
public class FmsTaxRefundOperationLog extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 操作类型，取值见 TaxRefundOperationTypeEnum：1电子报关单XML文件导入、2电子报关单XML文件删除、3退税申报单文件导入、
     * 4退税申报单导入记录删除、5货物报关单列表文件导入、6货物报关单列表文件删除、7货物报关单单一文件导入、
     * 8货物报关单单一文件删除、9货物报关单原件导入、10货物报关单原件删除、11退税备案库文件上传、12退税备案库文件删除、
     * 13货物报关单列表导出、14退税备案库列表导出、15退税备案库资料导出。
     */
    @ApiModelProperty("操作类型（TaxRefundOperationTypeEnum，1~15）")
    private Integer operationType;

    @ApiModelProperty("操作数量")
    private Integer operationCount;

    @ApiModelProperty("操作说明快照")
    private String operationDesc;

    @ApiModelProperty("操作人ID")
    private Long operationBy;

    @ApiModelProperty("操作人姓名快照")
    private String operationByName;

    @ApiModelProperty("操作时间")
    private Date operationTime;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
