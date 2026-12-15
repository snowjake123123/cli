package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单接收人关联实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("销售询价单接收人关联实体类")
@TableName("biz_sale_inquiry_receive_relate")
public class BizSaleInquiryReceiveRelate implements Serializable {
    @Serial
    private static final long serialVersionUID = 4729687592292068338L;

    /**
     * 询价单id
     */
    @ApiModelProperty("询价单id")
    @TableField("inquiry_id")
    private Long inquiryId;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    @TableField("user_id")
    private Long userId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
