package com.huake.erp.bo.vo;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 商机线索关联项数量返回Vo
 *
 * @author lwk
 * @date 2025/03/08
 */
@ApiModel("商机线索关联项数量返回Vo")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueBaseRelationCountVo {

    /**
     * 日程数量
     */
    @ApiModelProperty("日程数量")
    private Long scheduleCount = NumberConstants.LONG_ZERO;

    /**
     * 线索日志数量
     */
    @ApiModelProperty("线索日志数量")
    private Long operateLogCount = NumberConstants.LONG_ZERO;

    /**
     * 相关线索数量
     */
    @ApiModelProperty("相关线索数量")
    private Long relationCount = NumberConstants.LONG_ZERO;
}
