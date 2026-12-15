package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysPost;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserDeptVo", description = "SysUserDeptVo 对象")
public class SysUserPostVo {

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("岗位信息")
    private List<SysPost> post;

}
