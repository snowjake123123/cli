package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 给用户设置值信息
 *
 * @author heyangyang
 * @since 2025-04-25
 */

@Getter
@Setter
public class CrmFollowUpMethodStatisticUserInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String realName;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("用户跟进方式统计信息")
    List<CrmFollowUpMethodStatisticTitleDataRespVo> titleDataList;

    @ApiModelProperty("总跟进数")
    private Long totalRecordCount = 0L;

}
