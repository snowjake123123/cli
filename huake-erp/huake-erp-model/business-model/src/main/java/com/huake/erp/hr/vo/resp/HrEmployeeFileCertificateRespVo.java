package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeFileCertificate;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-13
 */
@Data
public class HrEmployeeFileCertificateRespVo extends HrEmployeeFileCertificate {

    @ApiModelProperty("证件附件")
    private List<BizFileResp> certificateFileReq;
}
