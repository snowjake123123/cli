package com.huake.erp.user.vo.resp;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 登录后获取当前系统配置小数位响应实体类
 *
 * @author rex
 * @since 2025-01-06
 */
@ApiModel("登录后获取当前系统配置小数位响应实体类")
@Data
public class SysDecimalRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2888292816736103797L;

    @ApiModelProperty("小数位数")
    private Integer decimalDigit = NumberConstants.TWO;

    @ApiModelProperty(value = "补零开关")
    private Boolean zeroSwitch = Boolean.TRUE;

    @ApiModelProperty("打印小数位数")
    private Integer printDecimalDigit = NumberConstants.TWO;

    @ApiModelProperty(value = "打印补零开关")
    private Boolean printZeroSwitch = Boolean.TRUE;

    @ApiModelProperty("保留规则选项(1.指定小数位-不四舍五入（直接舍弃-小位数）,2.指定小数位-四舍五入,3.指定小数位-向上进位（大于零直接进位+1）)")
    private Integer decimalRuleType = NumberConstants.TWO;

}
