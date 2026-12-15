package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件营销-客群统计 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_customer_group_stat")
@ApiModel(value = "EdmUmailCustomerGroupStat", description = "邮件营销-客群统计")
public class EdmUmailCustomerGroupStat implements Serializable {

    @Serial
    private static final long serialVersionUID = -7228031327908017212L;

    @ApiModelProperty("客群ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long groupId;

    @ApiModelProperty("打开数量")
    private Integer openCount;

    @ApiModelProperty("点击数量")
    private Integer clickCount;

    @ApiModelProperty("订阅数量")
    private Integer subCount;

    @ApiModelProperty("退订数量")
    private Integer unsubCount;

    @ApiModelProperty("异常数量")
    private Integer exceptionCount;

    @ApiModelProperty("统计时间")
    private Date statTime;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
