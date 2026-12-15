package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 标题信息
 *
 * @author heyangyang
 * @since 2025-04-25
 */
@Getter
@Setter
public class CrmFollowUpMethodStatisticTitleRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3946903975220655445L;

    @ApiModelProperty("大标题内容")
    private String name;

    @ApiModelProperty("二级标题内容")
    private List<String> subNameList;
}
