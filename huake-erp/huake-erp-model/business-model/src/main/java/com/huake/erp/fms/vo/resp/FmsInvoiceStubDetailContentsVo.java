package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发票存根详情VO
 *
 * @author jiangzc
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubDetailContentsVo")
public class FmsInvoiceStubDetailContentsVo implements Serializable {

    /**
     * 发票内容明细ID
     */
    @TableId(value = "detail_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("发票内容明细ID")
    private Long detailId;

    /**
     * 发票存根ID
     */
    @ApiModelProperty("发票存根ID")
    private Long invoiceStubId;

    /**
     * 项目名称
     */
    @ApiModelProperty("项目名称")
    @Size(max = 50, message = "{Size.FmsInvoiceStubDetail.itemName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String itemName;

    /**
     * 税率
     */
    @ApiModelProperty("税率")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal taxRate;

    @ApiModelProperty("税率展示名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String taxRateCnName;
}
