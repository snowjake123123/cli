package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-02
 */
@Data
@ApiModel("员工档案-合同信息")
public class HrEmployeeFileContractVo extends HrEmployeeFileContract {

    @ApiModelProperty("合同附件")
    private List<BizFileReq> contractFileReq;

}
