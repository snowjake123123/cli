package com.huake.erp.workbenches.vo.resp;

import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 当月top返回数据
 *
 * @author heyangyang
 * @since 2023-07-13
 */

@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "StatMonthOrderCollectionTopVo", description = "当月top数据返回")
public class StatMonthOrderCollectionTopVo implements Serializable {
    /**
     * 用户id
     */
    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty("用户昵称")
    private String realName;

    @ApiModelProperty("头像")
    private String userAvatar;

    @ApiModelProperty("部门集合")
    private List<SysDept> sysDepts;

    @ApiModelProperty(value = "到账金额(人民币)")
    private BigDecimal arrivalAmount;

    @ApiModelProperty("页面显示金额")
    private String showAmount;

}
