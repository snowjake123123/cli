package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 拣配包装单基础信息表(WmsPackingBase)实体类
 *
 * @author jiangzc
 * @since 2023-04-27
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_packing_base")
@ApiModel(value = "WmsPackingBase", description = "拣配包装单基础信息表-实体类")
public class WmsPackingBase implements Serializable {

    @Serial
    private static final long serialVersionUID = 594775478405728161L;
    /**
     * 拣配包装单单据id
     */
    @TableId(value = "packing_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "ID")
    private Long packingId;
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
     * 单据状态 1 未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty("单据状态 1 未完成 2执行中 3已完成 4已作废")
    private Integer billStatus;
    /**
     * 检验状态 0 跳过检验、1 免检、2 未检验、3 已送检、4 已检验
     */
    @ApiModelProperty("检验状态 0 跳过检验、1 免检、2 未检验、3 已送检、4 已检验")
    private Integer checkStatus;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private String purchaseTypeName;
    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourcePreparedName;

    /**
     * 唛头相关销售订单id
     */
    @ApiModelProperty("唛头相关销售订单id")
    private Long markSourceOrderId;

    /**
     * 唛头相关销售订单类型
     */
    @ApiModelProperty("唛头相关销售订单类型")
    private Integer markSourceOrderType;
    /**
     * 订单备注
     */
    @ApiModelProperty("订单备注")
    private String remark;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    /**
     * 创建人(制单人)
     */
    @ApiModelProperty("创建人(制单人)")
    private Long createBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    @TableField(exist = false)
    private String createName;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("跟单员名称")
    @TableField(exist = false)
    private String followerName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Long createTime;

    /**
     * 修改人
     */
    @ApiModelProperty("修改人")
    private Long updateBy;

    /**
     * 修改时间
     */
    @ApiModelProperty("修改时间")
    private Long updateTime;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty
    private Long afterSalesOrderId;

    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String preparedName;

    /**
     * 最近一次提交登记的确认拣货操作号；随提交周期成对变化，撤回登记动作 8 时回溯原拣货流水
     */
    @ApiModelProperty("最近一次提交登记的确认拣货操作号")
    private String pickOperationId;

}
