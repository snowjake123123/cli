package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.PerfTransferUserInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效评估转交
 *
 * @author heyangyang
 * @since 2025-03-07
 */
@Getter
@Setter
@ApiModel(value = "PerfTransferReqVo", description = "绩效评估转交")
public class PerfTransferBatchReqVo implements Serializable {

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @NotNull(message = "{NotNull.PerfTransferBatchReqVo.evaluationIdList}")
    @Size(min = 1, message = "{Size.PerfTransferBatchReqVo.evaluationIdList}")
    private List<Long> evaluationIdList;

    /**
     * 转交理由
     */
    @ApiModelProperty(value = "转交理由")
    private String reason;

    /**
     * 转交人信息
     */
    @Size(min = 1, message = "{Size.PerfTransferBatchReqVo.transferUserInfoList}")
    List<PerfTransferUserInfo> transferUserInfoList;

}


