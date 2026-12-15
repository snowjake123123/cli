package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 登录日志筛选条件
 *
 * @author kimi
 * @since 2025-09-04
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysLoginLogReqVo", description = "SysLoginLogReqVo对象")
public class SysLoginLogReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5098799649408192196L;
    /**
     * 登录类型
     */
    @ApiModelProperty("登录类型")
    private List<Integer> loginTypeList;

}

