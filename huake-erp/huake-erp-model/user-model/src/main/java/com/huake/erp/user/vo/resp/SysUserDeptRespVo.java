package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 用户所属团队信息返回
 *
 * @author heyangyang
 * @since 2023-02-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserDeptRespVo", description = "SysUserDeptRespVo 对象")
public class SysUserDeptRespVo implements Serializable {

    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    private Long userId;

    /**
     * 所属团队
     */
    @ApiModelProperty("所属团队")
    private List<SysDept> depts;

}
