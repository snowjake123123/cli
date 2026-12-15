package com.huake.erp.user.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * APP端切换账号-查询可切换用户列表请求VO
 * <p>
 * 参考 SysUserReqVo 精简，搜索条件限定为姓名、英文名、部门、岗位
 * </p>
 *
 * @author codebuddy
 * @since 2026-05-22
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SwitchAccountUserReqVo", description = "APP端切换账号-查询可切换用户列表请求VO")
public class SwitchAccountUserReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("搜索关键字（模糊匹配姓名、英文名、部门、岗位）")
    private String keyword;

    @ApiModelProperty("部门ID集合（漏斗筛选）")
    private List<Long> deptIds;

    @ApiModelProperty("岗位ID集合（漏斗筛选）")
    private List<Long> postIds;
}
