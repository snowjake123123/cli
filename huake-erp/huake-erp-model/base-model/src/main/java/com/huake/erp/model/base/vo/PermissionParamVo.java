package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据权限范围参数 VO 所有需要数据权限过滤的都需要继承此类
 *
 * @author xiaokang
 * @since 2023-07-03
 */
@Setter
@Getter
@ToString
public class PermissionParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7890199010775571866L;

    @ApiModelProperty(value = "sql数据权限范围参数", hidden = true)
    private transient Map<String, Object> params = new HashMap<>();

    /**
     * 用户id集合
     */
    @ApiModelProperty(value = "用户id集合", hidden = true)
    private List<Long> userIdsPermission;

    /**
     * 部门id集合
     */
    @ApiModelProperty(value = "部门id集合", hidden = true)
    private List<Long> deptIdsPermission;

    /**
     * 岗位id集合
     */
    private List<Long> postIdsPermission;

    /**
     * 当前操作用户
     */
    private Long userId;
}

