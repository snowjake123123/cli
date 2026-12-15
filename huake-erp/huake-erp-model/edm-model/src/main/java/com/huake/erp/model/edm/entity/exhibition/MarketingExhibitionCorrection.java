package com.huake.erp.model.edm.entity.exhibition;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 展会信息纠错记录表。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_correction")
@ApiModel("展会信息纠错记录表")
public class MarketingExhibitionCorrection extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5125680589197374452L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @TableField("error_type")
    @ApiModelProperty("错误类型JSON数组")
    private String errorTypes;

    @ApiModelProperty("错误说明")
    private String errorDescription;

    @ApiModelProperty("处理状态：1待处理 2已处理")
    private Integer status;

    @ApiModelProperty("邮件发送状态：1待发送 2已发送 3发送失败")
    private Integer emailSendStatus;

    @ApiModelProperty("邮件发送时间")
    private Date emailSendTime;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
