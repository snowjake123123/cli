package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-13
 */
@Getter
@Setter
public class HrEmployeeFileEducationRespVo extends HrEmployeeFileEducation {

    @ApiModelProperty("学位证书")
    private List<BizFileResp> diplomaFileReq;

    @ApiModelProperty("学历证书")
    private List<BizFileResp> academicCertificateFileReq;
}
