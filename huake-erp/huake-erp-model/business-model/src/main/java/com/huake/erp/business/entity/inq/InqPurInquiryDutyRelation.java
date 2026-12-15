package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购负责人关联表（参与人编辑后同步至销售询价单，采购负责人关联具体产品）(InqPurInquiryDutyRelation)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_duty_relation")
@ApiModel(value = "InqPurInquiryDutyRelation对象", description = "采购负责人关联表")
public class InqPurInquiryDutyRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "采购询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "询价产品id")
    private Long pdInfoId;

    @ApiModelProperty(value = "人员id（参与人/采购负责人的系统用户id）")
    private Long userId;
    
    @ApiModelProperty(value = "人员名称（参与人）")
    @TableField(exist = false)
    private String userName;
    
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
