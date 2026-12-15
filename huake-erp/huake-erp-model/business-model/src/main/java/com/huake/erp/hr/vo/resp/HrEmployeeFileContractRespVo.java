package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-13
 */
@Data
public class HrEmployeeFileContractRespVo extends HrEmployeeFileContract {

    @ApiModelProperty("合同附件")
    private List<BizFileResp> contractFileReq;

}
