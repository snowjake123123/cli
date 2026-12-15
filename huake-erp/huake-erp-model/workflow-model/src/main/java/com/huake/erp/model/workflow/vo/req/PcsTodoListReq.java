package com.huake.erp.model.workflow.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PcsTodoListReq", description = "待办列表-入参")
public class PcsTodoListReq extends PageVO {

    @ApiModelProperty(value = "提交时间-开始")
    private Date startTime;

    @ApiModelProperty(value = "提交时间-结束")
    private Date endTime;

    @ApiModelProperty(value = "单据类型")
    private List<Integer> billTypeList;

    @ApiModelProperty(value = "待办人ID", hidden = true)
    private Long todoId;

    @ApiModelProperty("组织id列表")
    private List<Long> orgIdList;
}
