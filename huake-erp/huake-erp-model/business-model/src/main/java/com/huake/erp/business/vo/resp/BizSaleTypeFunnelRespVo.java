package com.huake.erp.business.vo.resp;

import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysDeptUserVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("销售类型漏斗接口")
public class BizSaleTypeFunnelRespVo {

    @ApiModelProperty(name = "制单人漏斗")
    private List<SysUser> userList = new ArrayList<>();

    @ApiModelProperty(name = "部门漏斗")
    private List<SysDeptUserVo> sysUserDept;

}
