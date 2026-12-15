package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysAccountReqVo", description = "SysAccountReqVo对象")
public class SysAccountReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2125848370205348700L;

    @ApiModelProperty("性别漏斗")
    private List<Long> sexFunnel;

}
