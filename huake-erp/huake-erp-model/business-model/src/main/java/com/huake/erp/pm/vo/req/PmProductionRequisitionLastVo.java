package com.huake.erp.pm.vo.req;

import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 领料入库单最近一次领料人和领料部门
 *
 * @author xiaokang
 * @since 2025-07-24
 */
@Setter
@Getter
@ToString
public class PmProductionRequisitionLastVo {

    @ApiModelProperty("领料人")
    private SysUserListVo returnUser;

    @ApiModelProperty("领料部门")
    private SysDeptListVo returnDept;

}
