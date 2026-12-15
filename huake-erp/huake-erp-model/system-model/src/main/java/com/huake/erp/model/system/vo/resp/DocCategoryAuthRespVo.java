package com.huake.erp.model.system.vo.resp;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 分类授权
 *
 * @author kimi
 * @since 2023-11-20
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "DocCategoryAuthRespVo", description = "分类授权响应参数")
@NoArgsConstructor
@AllArgsConstructor
public class DocCategoryAuthRespVo {

    @ApiModelProperty("objId")
    private Long objId;

    @ApiModelProperty("用户")
    private List<SysUserListVo> users = CollUtil.newArrayList();

    @ApiModelProperty("部门")
    private List<SysDeptListVo> depts = CollUtil.newArrayList();

    @ApiModelProperty("授权用户")
    private String authUserName;

    @ApiModelProperty("授权部门")
    private String authDeptName;

    public DocCategoryAuthRespVo(List<SysUserListVo> users, List<SysDeptListVo> depts) {
        this.users = users;
        this.depts = depts;
    }
}
