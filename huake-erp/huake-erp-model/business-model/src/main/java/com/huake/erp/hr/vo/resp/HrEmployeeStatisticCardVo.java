package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-04-13
 */

@Data
@ApiModel(value = "HrEmployeeStatisticCard", description = "员工档案统计卡片实体")
public class HrEmployeeStatisticCardVo implements Serializable {

    // ==================== 员工状态统计 ====================
    @ApiModelProperty(value = "在职人数(试用期+已转正+待岗/停工)")
    private Integer onJobCount;

    @ApiModelProperty(value = "试用期人数")
    private Integer probationCount;

    @ApiModelProperty(value = "已转正人数")
    private Integer regularCount;

    @ApiModelProperty(value = "已离职人数")
    private Integer resignedCount;

    // ==================== 在职员工的员工类型统计 ====================
    @ApiModelProperty(value = "全职人数(在职员工中)")
    private Integer fullTimeCount;

    @ApiModelProperty(value = "兼职人数(在职员工中)")
    private Integer partTimeCount;

    @ApiModelProperty(value = "实习人数(在职员工中)")
    private Integer internCount;

    @ApiModelProperty(value = "其他类型人数(在职员工中，包含：劳务派遣、外包、退休返聘、顾问及其他)")
    private Integer otherTypeCount;
}
