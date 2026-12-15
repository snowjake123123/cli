package com.huake.erp.bo.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.Digits;
import java.io.Serial;
import java.io.Serializable;

/**
 * 基础规则参数
 *
 * @author lwk
 * @date 2025/03/06
 */
@Setter
@Getter
@ToString(callSuper = true)
public class BoBasicsRuleParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 是否勾选启用
     */
    @ApiModelProperty("是否勾选启用,0未启用，1启用")
    private Boolean enabled;

    /**
     * 勾选的规则类型 参考 BoReleaseRuleEnum/BoReviceRuleEnum
     */
    @ApiModelProperty("勾选的规则类型 参考 BoReleaseRuleEnum/BoReviceRuleEnum")
    private Integer type;
    /**
     * 天数
     */
    @ApiModelProperty("天数")
    @Range(min = 1, max = 999, message = "{Range.BoBasicsRuleParam.days}")
    @Digits(integer = 3, fraction = 0, message = "天数必须是整数")
    private Integer days;
}
