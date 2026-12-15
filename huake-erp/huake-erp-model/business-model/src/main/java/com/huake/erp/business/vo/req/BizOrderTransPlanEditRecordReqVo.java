package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 运输方案卡片修改记录查询条件
 *
 * @author kimi
 * @since 2024-11-04
 **/
@Getter
@Setter
@ApiModel("运输方案卡片修改记录查询条件")
public class BizOrderTransPlanEditRecordReqVo extends PageVO {

    @ApiModelProperty(value = "卡片主键id")
    private Long cardId;
}
