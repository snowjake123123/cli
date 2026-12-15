package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;

/**
 * 销售退货入库单基础信息表(WmsSaleReturnEntry)实体类
 *
 * @author kimi
 * @since 2025-09-11
 **/
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_sale_return_entry")
@ApiModel(value = "WmsSaleReturnEntry", description = "销售退货入库单基础信息表-实体类")
public class WmsSaleReturnEntry extends BaseModel {

    @Serial
    private static final long serialVersionUID = 949602079571107637L;
    /**
     * 主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long entryId;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    @TableField(value = "flow_state")
    private Integer flowState;
    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 入库日期
     */
    @ApiModelProperty("入库日期")
    @NotNull(groups = {SubmitGroup.class, UpdateGroup.class}, message = "入库日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;
    /**
     * 业务类型 不调用基础资料以及辅助资料，0采购入库1生产入库
     */
    @ApiModelProperty("业务类型")
    private Integer entryType;

    @ApiModelProperty(value = "业务类型名称,可不传", hidden = true)
    @TableField(exist = false)
    private String entryTypeName;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceBillId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceBillCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型名称，可不传值")
    @TableField(exist = false)
    private String sourceBillTypeName;
    /**
     * 单据状态 0未完成1已完成
     */
    @ApiModelProperty("单据状态")
    private Integer billStatus;

    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id")
    private Long sourceBillPreparedId;

    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedName;
    /**
     * 到货日期
     */
    @ApiModelProperty("到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date arrivalDate;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 备注
     */
    @Size(groups = {SubmitGroup.class, UpdateGroup.class},
            max = NumberConstants.TWO_HUNDRED, message = "备注长度不能超过200字符")
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;
    /**
     * 检验状态
     */
    @ApiModelProperty("检验状态 2 未检验、3 已送检、4 已检验")
    private Integer inspectionStatus;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @NotBlank(groups = SubmitGroup.class, message = "请先选择仓库再提交")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String warehouseName;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NotNull(groups = SubmitGroup.class, message = "请先选择仓库再提交")
    private Long warehouseId;
    
    @ApiModelProperty("销售订单订单号")
    private Long saleOrderId;

    @ApiModelProperty("销售订单订单号")
    private String saleOrderCode;

    @ApiModelProperty("销售订单订单号")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateName;
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("WMS销售退货确认入库操作号")
    private String wmsInboundOperationId;

    /**
     * 协作人名称
     */
    @ApiModelProperty(value = "协作人名称")
    @TableField(exist = false)
    private String cooperationName;


    public void setSaleOrderCreateBy(Long saleOrderCreateBy) {
        this.saleOrderCreateBy = saleOrderCreateBy;
    }
}

