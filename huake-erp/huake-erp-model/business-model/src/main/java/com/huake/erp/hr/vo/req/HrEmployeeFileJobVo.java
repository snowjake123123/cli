package com.huake.erp.hr.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-10
 */
@Data
@ApiModel("员工档案-工作信息")
public class HrEmployeeFileJobVo extends HrEmployeeFileJob {

    @ApiModelProperty("部门id列表")
    private List<HrEmployeeFileDeptPostVo> deptPostInfos;

    @Getter
    @Setter
    public static class HrEmployeeFileDeptPostVo {
        @TableField("employee_id")
        @ApiModelProperty("员工ID")
        private Long employeeId;

        @TableField("dept_id")
        @ApiModelProperty("部门ID")
        private Long deptId;

        @TableField("post_id")
        @ApiModelProperty("岗位ID")
        private Long postId;

        @TableField("direct_manager_id")
        @ApiModelProperty("直属主管ID")
        private Long directManagerId;

        @TableField("sub_manager_id")
        @ApiModelProperty("分属主管ID")
        private Long subManagerId;

        @TableField("is_main")
        @ApiModelProperty("是否为主")
        private Boolean isMain;

    }
}
