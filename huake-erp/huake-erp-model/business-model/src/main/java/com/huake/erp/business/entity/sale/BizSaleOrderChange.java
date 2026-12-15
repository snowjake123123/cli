package com.huake.erp.business.entity.sale;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 销售变更单表
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售变更单表")
@TableName("biz_sale_order_change")
public class BizSaleOrderChange extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("变更单主键")
    private Long id;

    @TableField("change_code")
    @ApiModelProperty("单据编号")
    private String changeCode;

    @TableField("change_time")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date changeTime;

    @TableField("source_order_type")
    @ApiModelProperty("订单类型 12-内销订单 13-出口订单")
    private Integer sourceOrderType;

    @TableField("source_order_id")
    @ApiModelProperty("关联的原订单 ID")
    private Long sourceOrderId;

    @TableField("source_order_code")
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @TableField("source_order_status")
    @ApiModelProperty("源单状态")
    private Integer sourceOrderStatus;

    @TableField("source_prepared_by")
    @ApiModelProperty("源制单人ID")
    private Long sourcePreparedBy;

    @TableField("source_prepared_name")
    @ApiModelProperty("源制单人名字")
    private String sourcePreparedName;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("change_reason")
    @ApiModelProperty("变更理由")
    private String changeReason;

    @TableField("order_status")
    @ApiModelProperty("单据状态（1-未完成，2-执行中，3-已完成）")
    private Integer orderStatus;

    @TableField("prepared_by")
    @ApiModelProperty("变更人ID")
    private Long preparedBy;

    @TableField("prepared_name")
    @ApiModelProperty("变更人名字")
    private String preparedName;

    @TableField("customer_id")
    @ApiModelProperty("客户id")
    private Long customerId;

    @TableField("original_customer_id")
    @ApiModelProperty("原始客户ID")
    private Long originalCustomerId;

    @TableField("customer_code")
    @ApiModelProperty("客户编码")
    private String customerCode;

    @TableField("customer_name")
    @ApiModelProperty("客户名称")
    private String customerName;

    @TableField("submit_time")
    @ApiModelProperty("提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    @TableField("is_init_version")
    @ApiModelProperty("是否初始化版本")
    private Boolean isInitVersion = false;

    @TableField("version")
    @ApiModelProperty("版本(乐观锁)")
    private Integer version;

    @TableField(exist = false)
    @ApiModelProperty("版本号字符")
    private String versionStr;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    public String getVersionStr() {
        if (version == null) {
            return null;
        }
        return "V" + version;
    }
}
