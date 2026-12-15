package com.huake.erp.business.entity.purchase;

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
 * 采购询价单接收人关联实体类
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("销售询价单接收人关联实体类")
@TableName("biz_pur_inquiry_receive_relate")
public class BizPurInquiryReceiveRelate implements Serializable {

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
