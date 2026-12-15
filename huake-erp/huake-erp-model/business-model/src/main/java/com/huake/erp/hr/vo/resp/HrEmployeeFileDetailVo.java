package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeFileBank;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 员工档案详细信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Getter
@Setter
@ToString
@ApiModel(description = "员工档案详细信息响应实体类", value = "HrEmployeeFileDetailVo")
public class HrEmployeeFileDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -4279086711555913552L;

    @ApiModelProperty("基础信息")
    private HrEmployeeFileBase baseInfo;

    @ApiModelProperty("工作信息")
    private HrEmployeeJobRespVo job;

    @ApiModelProperty("家庭信息列表")
    private List<HrEmployeeFileFamily> familyList;

    @ApiModelProperty("紧急联系人")
    private HrEmployeeFileEmergency emergency;

    @ApiModelProperty("教育背景列表")
    private List<HrEmployeeFileEducationRespVo> educationList;

    @ApiModelProperty("工作经历列表")
    private List<HrEmployeeFileWorkExp> workExpList;

    @ApiModelProperty("资格证书列表")
    private List<HrEmployeeFileCertificateRespVo> certificateList;

    @ApiModelProperty("合同信息列表")
    private List<HrEmployeeFileContractRespVo> contractList;

    @ApiModelProperty("银行账户信息")
    private HrEmployeeFileBank bank;

    @ApiModelProperty("证件信息")
    private HrEmployeeFileCredential credential;

    @ApiModelProperty("个人资料")
    private List<BizFileResp> personalData;

}
