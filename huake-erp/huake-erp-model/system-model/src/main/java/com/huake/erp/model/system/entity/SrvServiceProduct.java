package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 服务商品实体，服务订单的可选商品目录（本期仅脚本预置，无管理界面），
 * 一张表承载三类服务的联动映射配置。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_service_product")
@ApiModel(value = "SrvServiceProduct", description = "服务商品表")
public class SrvServiceProduct extends BaseModel {

    /**
     * 商品ID（雪花主键）
     */
    @ApiModelProperty("商品ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long productId;

    /**
     * 服务类型:1版本套餐 2功能模块 3资源增购
     */
    @ApiModelProperty("服务类型:1版本套餐 2功能模块 3资源增购")
    private Integer serviceType;

    /**
     * 商品名称（展示给管理端下单与业务端已购服务）
     */
    @ApiModelProperty("商品名称")
    private String productName;

    /**
     * 标准单价（元，新订单默认单价，可临时改写）
     */
    @ApiModelProperty("标准单价(元)")
    private BigDecimal standardPrice;

    /**
     * 联动目标类型:1版本pv 2菜单menu 3资源池quota_pool
     */
    @ApiModelProperty("联动目标类型:1版本 2菜单 3资源池")
    private Integer linkTargetType;

    /**
     * 联动目标值:版本=pv_id / 菜单=menu_ids逗号串 / 资源池=池编号(1账号上限 2组织上限 3物流余量 4邮件余量 5用户数量上限)
     */
    @ApiModelProperty("联动目标值")
    private String linkTargetValue;

    /**
     * 排序号（级联下拉展示顺序）
     */
    @ApiModelProperty("排序号")
    private Integer sortNo;

    /**
     * 状态:1启用 0停用（停用商品不可下单）
     */
    @ApiModelProperty("状态:1启用 0停用")
    private Integer status;

    /**
     * 备注（商品说明，管理端内部使用）
     */
    @ApiModelProperty("备注")
    private String remark;
}
