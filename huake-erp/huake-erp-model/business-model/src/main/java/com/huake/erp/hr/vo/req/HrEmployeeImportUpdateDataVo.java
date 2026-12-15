package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.entity.HrEmployeeFileBank;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import lombok.Data;

import java.util.List;

/**
 * 员工档案覆盖导入更新数据VO
 */
@Data
public class HrEmployeeImportUpdateDataVo {

    /**
     * 更新基础信息列表
     */
    private List<HrEmployeeFileBase> baseList;

    /**
     * 更新工作信息列表
     */
    private List<HrEmployeeFileJob> jobList;

    /**
     * 更新工作信息列表
     */
    private List<HrEmployeeJobHistory> jobHistoryList;

    /**
     * 新增非主部门记录列表
     */
    private List<HrEmployeeFileDeptPost> deptPostList;

    /**
     * 更新证件信息列表
     */
    private List<HrEmployeeFileCredential> credentialList;

    /**
     * 更新银行信息列表
     */
    private List<HrEmployeeFileBank> bankList;

    /**
     * 更新紧急联系人列表
     */
    private List<HrEmployeeFileEmergency> emergencyList;

    /**
     * 更新教育信息列表
     */
    private List<HrEmployeeFileEducation> educationList;

    /**
     * 更新工作经历列表
     */
    private List<HrEmployeeFileWorkExp> workExpList;

    /**
     * 更新合同信息列表
     */
    private List<HrEmployeeFileContract> contractList;
}
