package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 服务订单明细行实体：一张订单可包含多个服务商品，商品快照与联动配置按行保存；
 * 提交时逐行执行资源联动，行级回写联动前后值快照。
 * 行随单头生命周期管理：草稿阶段整体重写/删除均为物理 DELETE，不参与逻辑删除（见 SrvOrderBaseModel）。
 *
 * @author 杨海生
 * @since 2026-09-07
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_service_order_item")
@ApiModel(value = "SrvServiceOrderItem", description = "服务订单明细行表")
public class SrvServiceOrderItem extends SrvOrderBaseModel {

    /**
     * 明细行ID（雪花主键）
     */
    @ApiModelProperty("明细行ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long itemId;

    /**
     * 订单ID（所属单头）
     */
    @ApiModelProperty("订单ID")
    private Long orderId;

    /**
     * 商品ID
     */
    @ApiModelProperty("商品ID")
    private Long productId;

    /**
     * 商品名称快照（下单时从服务商品复制，商品配置变更不改写历史单）
     */
    @ApiModelProperty("商品名称快照")
    private String productName;

    /**
     * 服务类型快照:1版本套餐 2功能模块 3资源增购（允许一单混合类型）
     */
    @ApiModelProperty("服务类型:1版本套餐 2功能模块 3资源增购")
    private Integer serviceType;

    /**
     * 订单类型:1增加 2减少（行级语义：不同商品可各自增减；
     * 版本套餐/功能模块行固定为1，仅资源增购行可选2用于逆向纠错）
     */
    @ApiModelProperty("订单类型:1增加 2减少")
    private Integer orderType;

    /**
     * 联动目标类型:1版本pv 2菜单menu 3资源池quota_pool（商品配置带出快照）
     */
    @ApiModelProperty("联动目标类型:1版本 2菜单 3资源池")
    private Integer linkTargetType;

    /**
     * 联动目标值快照:版本=pv_id / 菜单=menu_ids逗号串 / 资源池=池编号(1账号上限 2组织上限 3物流余量 4邮件余量 5用户数量上限)
     */
    @ApiModelProperty("联动目标值快照")
    private String linkTargetValue;

    /**
     * 数量（正整数，账号数/组织数按个）
     */
    @ApiModelProperty("数量")
    private Integer quantity;

    /**
     * 单价（元，默认商品标准单价可改，>=0 两位小数）
     */
    @ApiModelProperty("单价(元)")
    private BigDecimal unitPrice;

    /**
     * 行小计 = 数量 × 单价，服务端计算不信任前端；单头原价 = 各行小计之和
     */
    @ApiModelProperty("行小计(元)")
    private BigDecimal originalAmount;

    /**
     * 联动前值快照（账号上限/组织上限/余量/授权菜单数，版本套餐为 null）
     */
    @ApiModelProperty("联动前值")
    private Long quotaBefore;

    /**
     * 联动后值快照
     */
    @ApiModelProperty("联动后值")
    private Long quotaAfter;
}
