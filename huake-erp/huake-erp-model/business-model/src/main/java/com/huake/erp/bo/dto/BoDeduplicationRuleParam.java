package com.huake.erp.bo.dto;

import com.huake.erp.bo.enums.BoDuplicationFieldEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.Digits;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 重复规则参数
 *
 * @author lwk
 * @date 2025/03/06
 */
@Setter
@Getter
@ToString(callSuper = true)
public class BoDeduplicationRuleParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 重复字段
     */
    @ApiModelProperty(value = "重复字段")
    private List<Integer> fields;
    /**
     * 天数
     */
    @ApiModelProperty("天数")
    @Range(min = 1, max = 999, message = "{Range.BoDeduplicationRuleParam.days}")
    @Digits(integer = 3, fraction = 0, message = "天数必须是整数")
    private Integer days;

    /**
     * 重复字段
     */
    @ApiModelProperty(value = "重复字段", hidden = true)
    private List<BoDuplicationFieldEnum> fieldEnums;
}
