package com.huake.erp.hr.entity.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@TableName("perf_scheme_exam_candidate")
@ApiModel("绩效方案被考核人关联表")
public class PerfSchemeExamCandidate implements Serializable {
    @Serial
    private static final long serialVersionUID = -4048743834553793257L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("scheme_id")
    @ApiModelProperty("方案id")
    private Long schemeId;

    @TableField("user_id")
    @ApiModelProperty("被考核人id")
    private Long userId;

    @TableField("user_name")
    @ApiModelProperty("被考核人姓名")
    private String userName;

    @TableField("post_id")
    @ApiModelProperty("岗位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("dept_id")
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("部门名称")
    private String deptName;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PerfSchemeExamCandidate that)) {
            return false;
        }
        return Objects.equals(postId, that.postId) &&
                Objects.equals(deptId, that.deptId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(postId, deptId);
    }

}
