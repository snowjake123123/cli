package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.Set;

/**
 * 员工档案列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "HrEmployeeFilePageReqVo", description = "员工档案列表查询参数实体类")
public class HrEmployeeFilePageReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -8304076693420648127L;

    @ApiModelProperty("左侧树结构所选部门id")
    private Long deptId;

    @ApiModelProperty("查询部门范围")
    private List<Long> deptIds;

    @ApiModelProperty("所属部门漏斗（主部门id集合）")
    private List<Long> mainDeptIds;

    @ApiModelProperty("岗位名称漏斗（主岗位id集合）")
    private List<Long> mainPostIds;

    @ApiModelProperty("员工状态，1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private List<Integer> employeeStatus;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘  8-顾问 9-其他")
    private List<Integer> employeeTypes;

    @ApiModelProperty(value = "部门漏斗勾选\"为空\"（-99哨兵值），由Service层标记，前端无需传入", hidden = true)
    private Boolean mainDeptEmptySelected;

    @ApiModelProperty(value = "岗位漏斗勾选\"为空\"（-99哨兵值），由Service层标记，前端无需传入", hidden = true)
    private Boolean mainPostEmptySelected;

    @ApiModelProperty("组织id")
    private Long orgId;

    // ========== 数据权限相关字段（由Service层注入，前端无需传入）==========

    @ApiModelProperty(value = "是否拥有全部数据权限", hidden = true)
    private Boolean hasAllPermission;

    @ApiModelProperty(value = "数据权限-可见部门IDs", hidden = true)
    private Set<Long> permissionDeptIds;

    @ApiModelProperty(value = "数据权限-可见员工IDs（当前用户作为主管的员工）", hidden = true)
    private Set<Long> permissionEmployeeIds;

}
