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
 * 销售、采购询价单参与人(InqInquiryPerson)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_inquiry_person")
@ApiModel(value = "InqInquiryPerson对象", description = "销售、采购询价单参与人")
public class InqInquiryPerson implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "销售询价单id")
    private Long saleInquiryId;

    @ApiModelProperty(value = "采购询价单id")
    private Long purInquiryId;

    @ApiModelProperty(value = "人员id（参与人）")
    private Long userId;

    @ApiModelProperty(value = "人员名称（参与人）")
    @TableField(exist = false)
    private String userName;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
