package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.HrEmployeeFileEducation;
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
@ApiModel("员工档案-教育背景")
public class HrEmployeeFileEducationVo extends HrEmployeeFileEducation {

    @ApiModelProperty("学位证书")
    private List<BizFileReq> diplomaFileReq;

    @ApiModelProperty("学历证书")
    private List<BizFileReq> academicCertificateFileReq;
}
