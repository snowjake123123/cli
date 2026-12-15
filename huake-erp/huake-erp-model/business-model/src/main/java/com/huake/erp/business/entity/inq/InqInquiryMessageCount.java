package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售、采购询价单未读消息表
 * 数据库表：biz_inq_inquiry_message_count
 *
 * @author kimi
 * @date 2026-01-15
 */
@Data
@TableName("biz_inq_inquiry_message_count")
public class InqInquiryMessageCount implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 询价单id
     */
    @TableField("inquiry_id")
    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;

    /**
     * 人员id
     */
    @TableField("user_id")
    @ApiModelProperty(value = "人员id")
    private Long userId;

    /**
     * 未读消息数
     */
    @TableField("count")
    @ApiModelProperty(value = "未读消息数")
    private Integer count;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @TableField("tenant_id")
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    public String inquiryIdUserId() {
        return inquiryId + "_" + userId;
    }
}
