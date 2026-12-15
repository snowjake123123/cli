package com.huake.erp.business.entity.cancel;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 订单作废发起记录表(BizOrderCancelFlow)实体类
 *
 * @author xiaokang
 * @since 2024-11-11 13:28:15
 */
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
@TableName(value = "biz_order_cancel_flow")
@ApiModel(value = "BizOrderCancelFlow", description = "订单作废发起记录表-实体类")
public class BizOrderCancelFlow extends BaseModel {

    @Serial
    private static final long serialVersionUID = 911835722752366635L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId
    private Long flowId;
    /**
     * 类型0-作废1-关闭
     */
    @ApiModelProperty("类型0-作废1-关闭")
    private Integer flowType;
    /**
     * 作废流程状态 0-进行中 1-已完成 2-异常终止
     */
    @ApiModelProperty("作废流程状态 0-进行中 1-已完成 2-异常终止")
    private Integer flowStatus;
    /**
     * 源订单ID
     */
    @ApiModelProperty("源订单ID")
    @TableField(exist = false)
    private Long sourceOrderId;
    /**
     * 源订单类型
     */
    @ApiModelProperty("源订单类型")
    @TableField(exist = false)
    private Integer sourceOrderType;
    /**
     * 源订单编号
     */
    @ApiModelProperty("源订单编号")
    @TableField(exist = false)
    private String sourceOrderCode;
    /**
     * 源订单原状态
     */
    @ApiModelProperty("源订单原状态")
    @TableField(exist = false)
    private Integer sourceOrderStatus;
    /**
     * 作废类型 0-内部原因 1-外部原因
     */
    @ApiModelProperty("作废类型 0-内部原因 1-外部原因 2-其他原因")
    private Integer cancelType;
    /**
     * 作废理由
     */
    @ApiModelProperty("作废理由")
    private String cancelReason;
    /**
     * 创建人id
     */
    @ApiModelProperty("创建人名称")
    private String createName;
    /**
     * 更新人名称
     */
    @ApiModelProperty("更新人名称")
    private String updateName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "制单人列表", hidden = true)
    @TableField(exist = false)
    private List<BizOrderCreatorVO> cancelCreators;

    @ApiModelProperty(value = "源订单对象", hidden = true)
    @TableField(exist = false)
    private Object sourceOrder;

    @ApiModelProperty("关联关系")
    @TableField(exist = false)
    private List<BizOrderCancelFlowRel> flowRels;

    public BizOrderCancelFlow(Long orderId, Integer sourceOrderType) {
        this.sourceOrderId = orderId;
        this.sourceOrderType = sourceOrderType;
    }
}


