package com.huake.erp.co.vo.req.task;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 任务list查询请求对象
 *
 * @author lwk
 * @date 2024/10/31
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoTaskManageListReqVo", description = "任务list查询请求对象")
public class CoTaskManageListReqVo extends KeywordVo {

    @ApiModelProperty("任务id")
    private Long taskId;

}
