package com.huake.erp.user.vo.resp;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用户下拉菜单Vo，适用于制单人、认领人之类的反参
 *
 * @author kimi
 * @since 2023-05-26
 **/
@Setter
@Getter
@ToString
@EqualsAndHashCode
@Builder
@ApiModel(value = "用户下拉菜单Vo，适用于制单人、认领人之类的反参")
@AllArgsConstructor
@NoArgsConstructor
public class SysUserListVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1740701982113261037L;

    @ApiModelProperty("id")
    private Long userId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门id")
    private String deptId;

    /**
     * 为用户列表添加"空"选项
     *
     * @param users 用户列表
     * @return 添加了"空"选项的用户列表
     */
    public static List<SysUserListVo> addEmptyClaimantOption(List<SysUserListVo> users) {
        SysUserListVo emptyOption = SysUserListVo.builder()
                .userId(CommonConstants.EMPTY_ID)
                .realName(CommonConstants.EMPTY_NAME)
                .build();

        List<SysUserListVo> result = CollUtil.newArrayList(emptyOption);
        result.addAll(users);
        return result;
    }
}
