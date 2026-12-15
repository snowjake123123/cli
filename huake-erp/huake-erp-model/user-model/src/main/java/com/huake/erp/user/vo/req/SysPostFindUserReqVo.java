package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 按岗位（可选叠加部门）查询用户请求对象。
 *
 * @author 杨海生
 * @since 2026-09-03
 */
@Getter
@Setter
@ApiModel(value = "SysPostFindUserReqVo", description = "按岗位（可选叠加部门）查询用户请求对象")
public class SysPostFindUserReqVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 岗位ID集合，必填。
     */
    @ApiModelProperty(value = "岗位ID集合", required = true)
    private List<Long> postIdList;

    /**
     * 部门ID集合，可选；非空时与岗位为并且关系过滤，为空时仅按岗位过滤。
     */
    @ApiModelProperty(value = "部门ID集合；非空时与岗位为并且关系过滤，为空时仅按岗位过滤")
    private List<Long> deptIdList;
}
