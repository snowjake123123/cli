package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.HrEmployeeFileCertificate;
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
@ApiModel("员工档案-资格证书信息")
public class HrEmployeeFileCertificateVo extends HrEmployeeFileCertificate {

    @ApiModelProperty("证件附件")
    private List<BizFileReq> certificateFileReq;
}
