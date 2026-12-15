package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysTrialApply;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 试用账号过期用户Vo
 *
 * @author xiaokang
 * @since 2024-08-20
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysTrialExpireUserVo", description = "SysTrialExpireUserVo 对象")
public class SysTrialExpireUserVo extends SysTrialApply {

    @ApiModelProperty("账号id")
    private Long accountId;

}
