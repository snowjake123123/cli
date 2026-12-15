package com.huake.erp.fms.filing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 备案资料行（一行 = 一张关联单据,是"部分上传 n/m"的统计单位——n=行下已上传文件数,m=该类型关联单据行数）。
 *
 * <p>表关系:归属主表经 filing_id;行下文件挂 fms_tax_refund_filing_material_file.material_id;
 * 行唯一键 = (materialType, relatedBillType, relatedBillId),资料惰性重建(FmsTaxRefundFilingMaterialSyncService)
 * 即按此三元组对齐。</p>
 *
 * <p>manual_flag 语义：0 关联单据行，1 未关联单据行。每票每种资料固定保留一条未关联行，
 * 来源失效时将该关联行上的手传文件移到同类未关联行。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_filing_material")
public class FmsTaxRefundFilingMaterial extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("退税备案库主表ID")
    private Long filingId;

    @ApiModelProperty("报关单号")
    private String customsNo;

    /**
     * 资料类型，取值见 FilingMaterialTypeEnum：1销售合同、2采购合同、3进项发票、4报关单证、5收汇凭证、6提运单、7运单、8退税申报表。
     */
    @ApiModelProperty("资料类型：1销售合同、2采购合同、3进项发票、4报关单证、5收汇凭证、6提运单、7运单、8退税申报表（FilingMaterialTypeEnum）")
    private Integer materialType;

    @TableField("related_bill_type")
    @ApiModelProperty("关联单据类型（BizSourceBillTypeEnum），未关联时为空")
    private Integer relatedBillType;

    @ApiModelProperty("关联单据ID")
    private Long relatedBillId;

    @ApiModelProperty("关联单据编号")
    private String relatedBillNo;

    @ApiModelProperty("资料行类型：0关联单据行、1未关联单据行")
    private Integer manualFlag;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
