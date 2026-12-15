package com.huake.erp.hr.entity.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-21
 */
@Getter
@Setter
@ToString
@TableName("perf_scheme_carbon_copy_recipient")
@ApiModel("绩效方案抄送人关联信息表")
public class PerfSchemeCarbonCopyRecipient implements Serializable {

    @Serial
    private static final long serialVersionUID = 7651806872555394344L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("scheme_id")
    @ApiModelProperty("方案id")
    private Long schemeId;

    @NotNull(message = "{NotNull.PerfSchemeCarbonCopyRecipient.userId}")
    @TableField("user_id")
    @ApiModelProperty("抄送人id")
    private Long userId;

    @NotBlank(message = "{NotBlank.PerfSchemeCarbonCopyRecipient.userName}")
    @TableField("user_name")
    @ApiModelProperty("抄送人名称")
    private String userName;

}
