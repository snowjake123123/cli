package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 方案考核周期人员信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-04
 */
@Getter
@Setter
@ToString
@ApiModel("方案考核周期人员信息")
public class SchemeCyclePersonnelInfo implements Serializable {
    @Serial
    private static final long serialVersionUID = 9136968827525619720L;

    @ApiModelProperty("格式化后的考核周期")
    private String cycleTimeStr;

    @ApiModelProperty("考核周期")
    private Date cycleTime;

    @ApiModelProperty("被考核人姓名")
    private String userName;

}
