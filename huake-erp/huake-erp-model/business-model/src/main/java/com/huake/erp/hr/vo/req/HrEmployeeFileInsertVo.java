package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.HrEmployeeFileBank;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 员工档案信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeFileVo", description = "员工档案信息实体类（cu）")
public class HrEmployeeFileInsertVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8957011250465290200L;

    @ApiModelProperty("基本信息")
    private HrEmployeeFileBase baseInfo;

    @ApiModelProperty("工作信息")
    private HrEmployeeFileJobVo job;

    @ApiModelProperty("家庭信息")
    private List<HrEmployeeFileFamily> familyList;

    @ApiModelProperty("紧急联系人")
    private HrEmployeeFileEmergency emergency;

    @ApiModelProperty("教育背景列表")
    private List<HrEmployeeFileEducationVo> educationList;

    @ApiModelProperty("工作经历列表")
    private List<HrEmployeeFileWorkExp> workExpList;

    @ApiModelProperty("资格证书列表")
    private List<HrEmployeeFileCertificateVo> certificateList;

    @ApiModelProperty("合同信息列表")
    private List<HrEmployeeFileContractVo> contractList;

    @ApiModelProperty("银行账户")
    private HrEmployeeFileBank bank;

    @ApiModelProperty("证件信息")
    private HrEmployeeFileCredential credential;

    @ApiModelProperty("个人资料")
    private List<BizFileReq> personalData;

}
