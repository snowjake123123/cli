package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 行政考勤组工作周，每组七条（周一至周日）。
 *
 * <p>工作日必须引用班次，休息日班次为空；引用的是班次ID（hr_att_shift.id，单行模型即实体ID）。
 * 表含 delete_flag 等公共字段，继承 {@link BaseModel}，org_id 自声明。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName("hr_att_group_workday")
@ApiModel("行政考勤组工作周")
public class HrAttGroupWorkday extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤组ID（hr_att_group.id）")
    @TableField(exist = false)
    private Long groupId;

    /**
     * 所属不可变组版本，不冗余稳定组ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("星期：1周一 2周二 3周三 4周四 5周五 6周六 7周日")
    private Integer weekDay;

    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @ApiModelProperty("引用班次ID（hr_att_shift.id），工作日必填，休息日为空")
    @TableField(exist = false)
    private Long shiftId;

    /**
     * 明确引用的不可变班次版本。
     */
    @ApiModelProperty("班次版本ID")
    private Long shiftVersionId;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
}
