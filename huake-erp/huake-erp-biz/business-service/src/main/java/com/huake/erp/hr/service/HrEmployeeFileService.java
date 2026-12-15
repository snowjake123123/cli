package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.ThreadTokenStoreStrategy;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBank;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileCertificate;
import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.enums.HrEducationTypeEnum;
import com.huake.erp.hr.enums.HrEmployeeEducationEnum;
import com.huake.erp.hr.enums.HrEmployeeIdCardTypeEnum;
import com.huake.erp.hr.enums.HrEmployeePoliticalStatusEnum;
import com.huake.erp.hr.enums.HrEmployeeJobHistoryStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.enums.HrJobNatureEnum;
import com.huake.erp.hr.enums.HrMaritalStatusEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.util.WorkAgeCalcUtil;
import com.huake.erp.hr.vo.req.EmployeeImportContext;
import com.huake.erp.hr.vo.req.HrEmployeeFileCertificateVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileContractVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileEducationVo;
import com.huake.erp.hr.vo.req.HrEmployeeDeptPostResolveResult;
import com.huake.erp.hr.vo.req.HrEmployeeFileInsertVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileJobVo;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeImportDataVo;
import com.huake.erp.hr.vo.req.HrEmployeeImportUpdateDataVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileCertificateRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileContractRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDeptPostRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDetailVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileEducationRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFilePageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeJobRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeStatisticCardVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysPostDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.AccountSourceEnum;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.event.AccountSyncEvent;
import com.huake.erp.user.event.UserEmployeeCreateEvent;
import com.huake.erp.user.event.UserEmployeeUpdateEvent;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysRoleService;
import com.huake.erp.user.service.SysUserExpansionService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.req.SysRegisterVo;
import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;

/**
 * 员工档案
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.EMPLOYEE_PHOTO})
public class HrEmployeeFileService extends ServiceImpl<HrEmployeeFileMapper, HrEmployeeFileBase> implements IFileObjService {

    private static final String ORDINARY_EMPLOYEES_ROLE_CODE = "ORDINARY_EMPLOYEES";

    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private HrEmployeeFileJobService employeeFileJobService;

    @Resource
    private HrEmployeeJobHistoryService jobHistoryService;
    @Resource
    private HrEmployeeFileDeptPostService employeeFileDeptPostService;

    @Resource
    private HrEmployeeFileFamilyContactService familyContactService;
    @Resource
    private HrEmployeeFileEmergencyService emergencyService;
    @Resource
    private HrEmployeeFileEducationService educationService;
    @Resource
    private HrEmployeeFileWorkExpService workExpService;
    @Resource
    private HrEmployeeFileCertificateService certificateService;
    @Resource
    private HrEmployeeFileContractService contractService;
    @Resource
    private HrEmployeeFileBankService bankService;
    @Resource
    private HrEmployeeFileCredentialService credentialService;
    @Resource
    private HrEmployeeImportDuplicateValidateService importDuplicateValidateService;

    @Resource
    private SysDeptService deptService;
    @Resource
    private SysPostService postService;

    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private HrEmployeeParamSettingService paramSettingService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysUserExpansionService sysUserExpansionService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private ImportProgressService importProgressService;

    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private BatchGetCodeService batchGetCodeService;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private HrEmployeeFileService selfService;
    @Resource
    private HrEmployeeFilePreCheckService employeeFilePreCheckService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> addEmployeeFile(HrEmployeeFileInsertVo dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        attendancePersonnel.lock(user.getTenantId(), user.getOrgId());
        if (hasDuplicateEducation(dto.getEducationList())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_EDUCATION_DUPLICATE);
        }
        if (hasDuplicateWorkExp(dto.getWorkExpList())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_WORK_EXP_DUPLICATE);
        }
        if (hasDuplicateContract(dto.getContractList())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_CONTRACT_DUPLICATE);
        }
        // 基础信息处理
        HrEmployeeFileBase baseInfo = dto.getBaseInfo();

        // 联系电话
        if (CharSequenceUtil.isNotBlank(baseInfo.getPhone())) {
            // 校验编码唯一性
            Long phoneCount = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeFileBase.class)
                    .eq(HrEmployeeFileBase::getPhone, baseInfo.getPhone())
                    .eq(HrEmployeeFileBase::getOrgId, user.getOrgId()));
            if (phoneCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_PHONE_DUPLICATE);
            }
        }
        // 证件类型+证件号码
        HrEmployeeFileCredential credential = dto.getCredential();
        long employeeId = IdWorker.getId();
        baseInfo.setId(employeeId);
        // 编码规则
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_FILE, BizSourceBillTypeEnum.EMPLOYEE_FILE,
                baseInfo.getId(), baseInfo.getEmployeeCode(), user.getOrgId(), user.getTenantId());
        baseInfo.setEmployeeCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        baseInfo.setOrgId(user.getOrgId());
        baseMapper.insert(baseInfo);

        // 工作信息
        HrEmployeeFileJobVo job = dto.getJob();
        job.setEmployeeId(employeeId);
        job.setOrgId(user.getOrgId());
        // 所属部门
        List<HrEmployeeFileJobVo.HrEmployeeFileDeptPostVo> deptPostInfos = job.getDeptPostInfos();
        if (CollUtil.isNotEmpty(deptPostInfos)) {
            List<HrEmployeeFileDeptPost> deptEntityList = new ArrayList<>();
            for (HrEmployeeFileJobVo.HrEmployeeFileDeptPostVo deptPostVo : deptPostInfos) {
                HrEmployeeFileDeptPost employeeFileDept = new HrEmployeeFileDeptPost();
                employeeFileDept.setEmployeeId(employeeId);
                employeeFileDept.setDeptId(deptPostVo.getDeptId());
                employeeFileDept.setPostId(deptPostVo.getPostId());
                employeeFileDept.setDirectManagerId(deptPostVo.getDirectManagerId());
                employeeFileDept.setSubManagerId(deptPostVo.getSubManagerId());
                employeeFileDept.setIsMain(deptPostVo.getIsMain());
                employeeFileDept.setOrgId(user.getOrgId());
                deptEntityList.add(employeeFileDept);
            }
            employeeFileDeptPostService.saveBatch(deptEntityList, 50);
        }

        employeeFileJobService.save(job);

        // 员工任职履历添加
        jobHistoryService.addEmployeeJobHistory(job);

        // 家庭信息
        List<HrEmployeeFileFamily> families = dto.getFamilyList();
        if (CollUtil.isNotEmpty(families)) {
            for (HrEmployeeFileFamily family : families) {
                family.setEmployeeId(employeeId);
                family.setOrgId(user.getOrgId());
            }
            familyContactService.saveBatch(families, 50);
        }

        // 紧急联系人
        HrEmployeeFileEmergency emergency = dto.getEmergency();
        if (emergency == null) {
            emergency = new HrEmployeeFileEmergency();
        }
        emergency.setEmployeeId(employeeId);
        emergency.setOrgId(user.getOrgId());
        emergencyService.save(emergency);

        // 所有关联附件
        List<BizFileReq> attachmentList = new ArrayList<>();

        // 教育背景
        educationSave(dto, employeeId, attachmentList, user);

        // 工作经历
        List<HrEmployeeFileWorkExp> workExpList = dto.getWorkExpList();
        if (CollUtil.isNotEmpty(workExpList)) {
            for (HrEmployeeFileWorkExp workExp : workExpList) {
                workExp.setEmployeeId(employeeId);
                workExp.setOrgId(user.getOrgId());
            }
            workExpService.saveBatch(workExpList, 50);
        }

        // 资格证书
        certificateSave(dto, employeeId, attachmentList, user);

        // 合同信息
        contractSave(dto, employeeId, attachmentList, user);

        // 银行账户
        HrEmployeeFileBank bank = dto.getBank();
        if (bank == null) {
            bank = new HrEmployeeFileBank();
        }
        bank.setEmployeeId(employeeId);
        bank.setOrgId(user.getOrgId());
        bankService.save(bank);

        // 证件信息
        credential.setEmployeeId(employeeId);
        credential.setOrgId(user.getOrgId());
        credentialService.save(credential);

        // 个人资料
        List<BizFileReq> personalData = dto.getPersonalData();
        if (CollUtil.isNotEmpty(personalData)) {
            for (BizFileReq personalDatum : personalData) {
                personalDatum.setObjId(employeeId);
                personalDatum.setObjType(FileObjTypeEnum.EMPLOYEE_PERSONAL_DATA.getObjType());
                attachmentList.add(personalDatum);
            }
        }

        // 插入所有关联附件
        sysFileService.updateFileRelated(attachmentList, null);

        attendancePersonnel.refresh(user.getTenantId(), user.getOrgId(), List.of(employeeId));

        return BaseResult.ofSuccess();
    }

    private boolean hasDuplicateEducation(List<HrEmployeeFileEducationVo> list) {
        Set<String> keys = new HashSet<>();
        if (CollUtil.isEmpty(list)) {
            return false;
        }
        for (HrEmployeeFileEducationVo item : list) {
            if (!keys.add(String.valueOf(item.getSchoolName()) + '|' + item.getStartDate() + '|' + item.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasDuplicateWorkExp(List<HrEmployeeFileWorkExp> list) {
        Set<String> keys = new HashSet<>();
        if (CollUtil.isEmpty(list)) {
            return false;
        }
        for (HrEmployeeFileWorkExp item : list) {
            if (!keys.add(String.valueOf(item.getCompanyName()) + '|' + item.getStartDate() + '|' + item.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasDuplicateContract(List<HrEmployeeFileContractVo> list) {
        Set<String> keys = new HashSet<>();
        if (CollUtil.isEmpty(list)) {
            return false;
        }
        for (HrEmployeeFileContractVo item : list) {
            if (!keys.add(String.valueOf(item.getSignCompany()) + '|' + item.getStartDate() + '|' + item.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    private void contractSave(HrEmployeeFileInsertVo dto, long employeeId, List<BizFileReq> attachmentList, SecurityUserInfo user) {
        List<HrEmployeeFileContractVo> contractList = dto.getContractList();
        if (CollUtil.isNotEmpty(contractList)) {
            List<HrEmployeeFileContract> insertEntityList = new ArrayList<>(contractList.size());
            for (HrEmployeeFileContractVo contractVo : contractList) {
                HrEmployeeFileContract contract = new HrEmployeeFileContract();
                BeanUtil.copyProperties(contractVo, contract);
                contract.setId(IdWorker.getId());
                contract.setEmployeeId(employeeId);
                contract.setOrgId(user.getOrgId());
                insertEntityList.add(contract);

                List<BizFileReq> contractFileReq = contractVo.getContractFileReq();
                if (CollUtil.isNotEmpty(contractFileReq)) {
                    for (BizFileReq bizFileReq : contractFileReq) {
                        bizFileReq.setObjId(contract.getId());
                        bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_CONTRACT.getObjType());
                        attachmentList.add(bizFileReq);
                    }
                }
            }
            contractService.saveBatch(insertEntityList, 50);
        }
    }

    private void educationSave(HrEmployeeFileInsertVo dto, long employeeId, List<BizFileReq> attachmentList, SecurityUserInfo user) {
        List<HrEmployeeFileEducationVo> educationList = dto.getEducationList();
        if (CollUtil.isNotEmpty(educationList)) {
            List<HrEmployeeFileEducation> insertEntityList = new ArrayList<>(educationList.size());
            for (HrEmployeeFileEducationVo hrEmployeeFileEducationVo : educationList) {
                HrEmployeeFileEducation education = new HrEmployeeFileEducation();
                BeanUtil.copyProperties(hrEmployeeFileEducationVo, education);
                long educationId = IdWorker.getId();
                education.setId(educationId);
                education.setEmployeeId(employeeId);
                education.setOrgId(user.getOrgId());
                insertEntityList.add(education);
                // 学位证书
                List<BizFileReq> diplomaFileReq = hrEmployeeFileEducationVo.getDiplomaFileReq();
                if (CollUtil.isNotEmpty(diplomaFileReq)) {
                    for (BizFileReq bizFileReq : diplomaFileReq) {
                        bizFileReq.setObjId(educationId);
                        bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_EDUCATION_DIPLOMA.getObjType());
                        attachmentList.add(bizFileReq);
                    }
                }

                // 学历证书
                List<BizFileReq> academicCertificateFileReq = hrEmployeeFileEducationVo.getAcademicCertificateFileReq();
                if (CollUtil.isNotEmpty(academicCertificateFileReq)) {
                    for (BizFileReq bizFileReq : academicCertificateFileReq) {
                        bizFileReq.setObjId(educationId);
                        bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_EDUCATION_ACADEMIC_CERTIFICATE.getObjType());
                        attachmentList.add(bizFileReq);
                    }
                }
            }
            educationService.saveBatch(insertEntityList, 50);
        }
    }

    private void certificateSave(HrEmployeeFileInsertVo dto, long employeeId, List<BizFileReq> attachmentList, SecurityUserInfo user) {
        List<HrEmployeeFileCertificateVo> certificateList = dto.getCertificateList();
        if (CollUtil.isNotEmpty(certificateList)) {
            ArrayList<HrEmployeeFileCertificate> insertEntityList = new ArrayList<>(certificateList.size());
            for (HrEmployeeFileCertificateVo certificateVo : certificateList) {
                HrEmployeeFileCertificate certificate = new HrEmployeeFileCertificate();
                BeanUtil.copyProperties(certificateVo, certificate);
                certificate.setId(IdWorker.getId());
                certificate.setEmployeeId(employeeId);
                certificate.setOrgId(user.getOrgId());
                insertEntityList.add(certificate);

                List<BizFileReq> certificateFileReq = certificateVo.getCertificateFileReq();
                if (CollUtil.isNotEmpty(certificateFileReq)) {
                    for (BizFileReq bizFileReq : certificateFileReq) {
                        bizFileReq.setObjId(certificate.getId());
                        bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_CERTIFICATE.getObjType());
                        attachmentList.add(bizFileReq);
                    }
                }
            }
            certificateService.saveBatch(insertEntityList, 50);
        }
    }

    public ErrorCodeModel baseCheck(EditPartialVo partialVo) {
        HrEmployeeFileBase employeeFileBase = baseMapper.selectById(partialVo.getId());
        if (ObjectUtil.isNull(employeeFileBase)) {
            return HrErrorCode.HR_EMPLOYEE_NOT_EXIST;
        }
        // 联系手机号和联系邮箱不能重复
        Map<String, Object> fieldMap = partialVo.getFieldMap();
        if (fieldMap.containsKey("phone")) {
            String phone = (String) fieldMap.get("phone");
            if (StrUtil.isNotBlank(phone)) {
                Long phoneCount = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeFileBase.class)
                        .ne(HrEmployeeFileBase::getId, partialVo.getId())
                        .eq(HrEmployeeFileBase::getPhone, phone)
                        .eq(HrEmployeeFileBase::getOrgId, employeeFileBase.getOrgId()));
                if (phoneCount > 0) {
                    return HrErrorCode.HR_EMPLOYEE_PHONE_DUPLICATE;
                }
            }
        }
        return null;
    }

    public BaseResult<HrEmployeeStatisticCardVo> getStatisticsCard(HrEmployeeFilePageReqVo reqVo) {
        buildParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.getStatisticsCard(reqVo));
    }

    /**
     * 所属部门漏斗（主部门维度，筛选条件与列表查询一致）
     */
    public BaseResult<Page<DownListVo>> getDeptFunnel(HrEmployeeFilePageReqVo reqVo) {
        buildParam(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getDeptFunnel(page, reqVo));
    }

    /**
     * 岗位名称漏斗（主岗位维度，筛选条件与列表查询一致）
     */
    public BaseResult<Page<DownListVo>> getPostFunnel(HrEmployeeFilePageReqVo reqVo) {
        buildParam(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getPostFunnel(page, reqVo));
    }

    private void buildParam(HrEmployeeFilePageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ObjectUtil.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        // 数据权限过滤
        hrEmployeePermissionService.applyPermission(reqVo, user);

        // 根据左侧选择部门查询部门范围（当前部门及所有叶子结点）
        List<Long> allChildrenDeptIds = Collections.emptyList();
        if (ObjectUtil.isNotNull(reqVo.getDeptId())) {
            allChildrenDeptIds = deptService.getAllChildrenDeptIds(reqVo.getDeptId(), reqVo.getOrgId());
        }
        reqVo.setDeptIds(allChildrenDeptIds);

        // 漏斗勾选"为空"(-99哨兵值)：标记后由 SQL 以 IS NULL 匹配无主部门/主岗位的员工
        reqVo.setMainDeptEmptySelected(isFunnelEmptySelected(reqVo.getMainDeptIds()));
        reqVo.setMainPostEmptySelected(isFunnelEmptySelected(reqVo.getMainPostIds()));
    }

    /**
     * 漏斗勾选项是否包含"为空"哨兵值(-99)
     */
    private boolean isFunnelEmptySelected(List<Long> funnelIds) {
        return CollUtil.isNotEmpty(funnelIds) && funnelIds.contains(-99L);
    }

    public BaseResult<Page<HrEmployeeFilePageRespVo>> employeeFilePage(HrEmployeeFilePageReqVo reqVo) {
        Page<HrEmployeeFilePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        buildParam(reqVo);

        // 排序字段转换
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }

        Page<HrEmployeeFilePageRespVo> employeeFilePage = baseMapper.getEmployeeFilePage(page, reqVo);
        if (CollUtil.isEmpty(employeeFilePage.getRecords())) {
            return BaseResult.ofSuccess(employeeFilePage);
        }

        List<HrEmployeeFilePageRespVo> records = employeeFilePage.getRecords();
        List<Long> employeeIds = records.stream().map(HrEmployeeFilePageRespVo::getId).filter(Objects::nonNull).toList();

        // 查询头像
        Map<Long, List<BizFileResp>> fileMap = fileRelatedSearchService.getFullFileMapByObjId(employeeIds, FileObjTypeEnum.EMPLOYEE_PERSONAL_DATA.getObjType());
        // 查询员工的任职履历
        List<HrEmployeeJobHistory> jobHistoryList = jobHistoryService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<>(HrEmployeeJobHistory.class)
                        .in(HrEmployeeJobHistory::getEmployeeId, employeeIds));
        Map<Long, List<HrEmployeeJobHistory>> employeeJobHistoriesMap = jobHistoryList.stream().collect(Collectors.groupingBy(HrEmployeeJobHistory::getEmployeeId));

        // 获取计算司龄规则
        List<HrParamSettingRespVo> settingsResp = paramSettingService.getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue()));
        if (CollUtil.isNotEmpty(settingsResp)) {
            HrParamSettingRespVo hrParamSettingRespVo = settingsResp.get(0);
            // 计算司龄
            Date nowDate = new Date();
            for (HrEmployeeFilePageRespVo record : records) {
                if (employeeJobHistoriesMap.containsKey(record.getId())) {
                    List<HrEmployeeJobHistory> employeeJobHistories = employeeJobHistoriesMap.get(record.getId());
                    String serviceYears = WorkAgeCalcUtil.calcWorkAge(
                            nowDate,
                            Integer.valueOf(hrParamSettingRespVo.getParamValue()),
                            employeeJobHistories
                    );
                    record.setServiceYears(serviceYears);
                }

                // 头像
                Optional.ofNullable(fileMap.get(record.getId()))
                        .ifPresent(fileResps -> fileResps.stream()
                                .filter(item -> FileBizTypeEnum.IDENTIFICATION_PHOTO.getBizType().equals(item.getBizType()))
                                .findFirst()
                                .ifPresent(photo -> record.setProfilePhoto(photo.getFilePath()))
                        );
            }
        }
        return BaseResult.ofSuccess(employeeFilePage);
    }


    /**
     * 按组织用户ID批量装配员工详情（基础信息与岗位状态）。
     *
     * <p>供考勤申请关联人员等批量校验场景复用，替代循环内逐人查询员工详情；
     * 本方法不装配部门岗位明细，需要完整档案时请使用 {@link #getEmployeeDetailByUserId(Long)}。</p>
     *
     * @param userIds 组织用户ID集合
     * @return 用户ID → 员工详情；无员工档案的用户不在结果中
     */
    public Map<Long, HrEmployeeFileDetailVo> mapEmployeeDetailByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return new HashMap<>();
        }
        // 基础信息按用户ID批量装载，口径与 getEmployeeByUserId 一致
        List<HrEmployeeFileBase> bases = list(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .in(HrEmployeeFileBase::getUserId, userIds));
        if (bases.isEmpty()) {
            return new HashMap<>();
        }
        // 岗位批量装载，仅用于在职状态校验
        Map<Long, HrEmployeeFileJob> jobByEmployeeId = employeeFileJobService
                .getJobByEmployeeIds(bases.stream().map(HrEmployeeFileBase::getId).toList()).stream()
                .filter(job -> job.getEmployeeId() != null)
                .collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId, job -> job, (first, second) -> first));
        Map<Long, HrEmployeeFileDetailVo> detailByUserId = new HashMap<>(bases.size());
        for (HrEmployeeFileBase base : bases) {
            HrEmployeeFileDetailVo detailVo = new HrEmployeeFileDetailVo();
            detailVo.setBaseInfo(base);
            HrEmployeeFileJob job = jobByEmployeeId.get(base.getId());
            if (ObjectUtil.isNotNull(job)) {
                HrEmployeeJobRespVo jobRespVo = new HrEmployeeJobRespVo();
                BeanUtil.copyProperties(job, jobRespVo);
                detailVo.setJob(jobRespVo);
            }
            detailByUserId.put(base.getUserId(), detailVo);
        }
        return detailByUserId;
    }

    /**
     * 查询当前组织内符合员工数据权限的候选档案，并填充所属部门。
     *
     * @param reqVo 员工筛选条件，空值按默认条件处理
     * @return 当前用户可选择的员工档案
     */
    public BaseResult<List<HrEmployeeFileSelectRespVo>> employeeSelectList(HrEmployeeFileSelectReqVo reqVo) {
        if (reqVo == null) {
            reqVo = new HrEmployeeFileSelectReqVo();
        }
        hrEmployeePermissionService.applyPermissionForSelect(reqVo, SecurityUtil.getUser());
        List<HrEmployeeFileSelectRespVo> employees = baseMapper.getEmployeeFileForRelationSelect(reqVo);
        employeeFileDeptPostService.fillEmployeeDepts(employees);
        return BaseResult.ofSuccess(employees);
    }

    public BaseResult<List<HrEmployeeFileSelectRespVo>> employeeSelectAllList(HrEmployeeFileSelectReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.getEmployeeFileSelect(reqVo));
    }


    public HrEmployeeFileDetailVo getEmployeeDetailByUserId(Long userId) {
        HrEmployeeFileBase employeeFileBase = getEmployeeByUserId(userId);
        if (ObjectUtil.isNull(employeeFileBase)) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }

        HrEmployeeFileDetailVo detailVo = new HrEmployeeFileDetailVo();
        detailVo.setBaseInfo(employeeFileBase);

        HrEmployeeFileJob job = employeeFileJobService.getJobByEmployeeId(employeeFileBase.getId());
        if (ObjectUtil.isNotNull(job)) {
            List<HrEmployeeFileDeptPostRespVo> deptPostListByEmployeeId = employeeFileDeptPostService.getDeptPostListByEmployeeId(employeeFileBase.getId());
            HrEmployeeJobRespVo jobRespVo = new HrEmployeeJobRespVo();
            BeanUtil.copyProperties(job, jobRespVo);
            jobRespVo.setDeptPostInfos(deptPostListByEmployeeId);
            detailVo.setJob(jobRespVo);
        }
        return detailVo;
    }

    /**
     * 查询员工档案详情，缺失的单记录子模块使用员工ID初始化待填写对象。
     *
     * @param employeeId 员工档案ID
     * @return 员工档案详情
     */
    public BaseResult<HrEmployeeFileDetailVo> detail(Long employeeId) {

        HrEmployeeFileBase employeeFileBase = baseMapper.selectById(employeeId);
        // 员工档案属于其它组织时按无数据处理，避免用其它组织的编号查看档案
        if (ObjectUtil.isNull(employeeFileBase)
                || !Objects.equals(employeeFileBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }

        HrEmployeeFileDetailVo detailVo = new HrEmployeeFileDetailVo();
        detailVo.setBaseInfo(employeeFileBase);

        HrEmployeeFileJob job = employeeFileJobService.getJobByEmployeeId(employeeId);
        HrEmployeeJobRespVo jobRespVo = new HrEmployeeJobRespVo();
        if (ObjectUtil.isNotNull(job)) {
            BeanUtil.copyProperties(job, jobRespVo);

            // 获取计算司龄规则
            List<HrParamSettingRespVo> settingsResp = paramSettingService.getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue()));
            if (CollUtil.isNotEmpty(settingsResp)) {
                // 查询员工的任职履历
                List<HrEmployeeJobHistory> employeeJobHistories = jobHistoryService.getBaseMapper()
                        .selectList(new LambdaQueryWrapper<>(HrEmployeeJobHistory.class)
                                .eq(HrEmployeeJobHistory::getEmployeeId, employeeId));

                HrParamSettingRespVo hrParamSettingRespVo = settingsResp.get(0);
                // 计算司龄
                Date nowDate = new Date();
                if (CollUtil.isNotEmpty(employeeJobHistories)) {
                    String serviceYears = WorkAgeCalcUtil.calcWorkAge(
                            nowDate,
                            Integer.valueOf(hrParamSettingRespVo.getParamValue()),
                            employeeJobHistories
                    );
                    jobRespVo.setServiceYears(serviceYears);
                }
            }
        } else {
            // 沿用紧急联系人约定，以员工ID作为占位记录ID。
            jobRespVo.setEmployeeId(employeeId);
            jobRespVo.setId(employeeId);
        }
        jobRespVo.setDeptPostInfos(employeeFileDeptPostService.getDeptPostListByEmployeeId(employeeId));
        detailVo.setJob(jobRespVo);

        List<HrEmployeeFileFamily> familyContactList = familyContactService.getFamilyContactList(employeeId);
        detailVo.setFamilyList(familyContactList);

        HrEmployeeFileEmergency emergencyContactByEmployeeId = emergencyService.getEmergencyContactByEmployeeId(employeeId);
        if (emergencyContactByEmployeeId == null) {
            // 无紧急联系人时，默认创建一个 且紧急联系人ID = 员工ID
            emergencyContactByEmployeeId = new HrEmployeeFileEmergency();
            emergencyContactByEmployeeId.setEmployeeId(employeeId);
            emergencyContactByEmployeeId.setId(employeeId);
        }
        detailVo.setEmergency(emergencyContactByEmployeeId);

        List<HrEmployeeFileEducation> educationList = educationService.getEducationListByEmployeeId(employeeId);
        if (CollUtil.isNotEmpty(educationList)) {
            List<HrEmployeeFileEducationRespVo> educationRespVos = new ArrayList<>();
            List<Long> educationIds = educationList.stream().map(HrEmployeeFileEducation::getId).toList();
            Map<Long, List<BizFileResp>> diplomaFileMap = fileRelatedSearchService.getFullFileMapByObjId(educationIds, FileObjTypeEnum.EMPLOYEE_EDUCATION_DIPLOMA.getObjType());
            Map<Long, List<BizFileResp>> fullFileMapByObjId = fileRelatedSearchService.getFullFileMapByObjId(educationIds, FileObjTypeEnum.EMPLOYEE_EDUCATION_ACADEMIC_CERTIFICATE.getObjType());
            for (HrEmployeeFileEducation education : educationList) {
                HrEmployeeFileEducationRespVo vo = new HrEmployeeFileEducationRespVo();
                BeanUtil.copyProperties(education, vo);
                vo.setDiplomaFileReq(Optional.ofNullable(diplomaFileMap.get(education.getId())).orElse(Collections.emptyList()));
                vo.setAcademicCertificateFileReq(Optional.ofNullable(fullFileMapByObjId.get(education.getId())).orElse(Collections.emptyList()));
                educationRespVos.add(vo);
            }
            detailVo.setEducationList(educationRespVos);
        }

        List<HrEmployeeFileWorkExp> workExpList = workExpService.getWorkExpListByEmployeeId(employeeId);
        detailVo.setWorkExpList(workExpList);

        List<HrEmployeeFileCertificate> certificateList = certificateService.getCertificateListByEmployeeId(employeeId);
        if (CollUtil.isNotEmpty(certificateList)) {
            List<HrEmployeeFileCertificateRespVo> certificateRespVos = new ArrayList<>();
            List<Long> certificateIds = certificateList.stream().map(HrEmployeeFileCertificate::getId).toList();
            Map<Long, List<BizFileResp>> certificateFileMap = fileRelatedSearchService.getFullFileMapByObjId(certificateIds, FileObjTypeEnum.EMPLOYEE_CERTIFICATE.getObjType());
            for (HrEmployeeFileCertificate certificate : certificateList) {
                HrEmployeeFileCertificateRespVo vo = new HrEmployeeFileCertificateRespVo();
                BeanUtil.copyProperties(certificate, vo);
                vo.setCertificateFileReq(Optional.ofNullable(certificateFileMap.get(certificate.getId())).orElse(Collections.emptyList()));
                certificateRespVos.add(vo);
            }
            detailVo.setCertificateList(certificateRespVos);
        }

        HrEmployeeFileBank bank = bankService.getBankByEmployeeId(employeeId);
        if (bank == null) {
            bank = new HrEmployeeFileBank();
            bank.setEmployeeId(employeeId);
            bank.setId(employeeId);
        }
        detailVo.setBank(bank);

        List<HrEmployeeFileContract> contractList = contractService.getContractListByEmployeeId(employeeId);
        if (CollUtil.isNotEmpty(contractList)) {
            List<HrEmployeeFileContractRespVo> contractRespVos = new ArrayList<>();
            List<Long> contractIds = contractList.stream().map(HrEmployeeFileContract::getId).toList();
            Map<Long, List<BizFileResp>> contractMap = fileRelatedSearchService.getFullFileMapByObjId(contractIds, FileObjTypeEnum.EMPLOYEE_CONTRACT.getObjType());
            for (HrEmployeeFileContract contract : contractList) {
                HrEmployeeFileContractRespVo vo = new HrEmployeeFileContractRespVo();
                BeanUtil.copyProperties(contract, vo);
                vo.setContractFileReq(Optional.ofNullable(contractMap.get(contract.getId())).orElse(Collections.emptyList()));
                contractRespVos.add(vo);
            }
            detailVo.setContractList(contractRespVos);
        }

        HrEmployeeFileCredential credential = credentialService.getCredentialByEmployeeId(employeeId);
        if (credential == null) {
            credential = new HrEmployeeFileCredential();
            credential.setEmployeeId(employeeId);
            credential.setId(employeeId);
        }
        detailVo.setCredential(credential);

        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.getFullFileByObjIdAndObjType(employeeId, FileObjTypeEnum.EMPLOYEE_PERSONAL_DATA.getObjType());
        detailVo.setPersonalData(fullFileByObjId);

        return BaseResult.ofSuccess(detailVo);
    }

    public BaseResult<String> serviceYears(Long employeeId) {
        HrEmployeeFileJob job = employeeFileJobService.getJobByEmployeeId(employeeId);
        if (ObjectUtil.isNull(job)) {
            return BaseResult.ofSuccess(StrUtil.EMPTY);
        }

        // 获取计算司龄规则
        List<HrParamSettingRespVo> settingsResp = paramSettingService.getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue()));
        if (CollUtil.isNotEmpty(settingsResp)) {
            // 查询员工的任职履历
            List<HrEmployeeJobHistory> employeeJobHistories = jobHistoryService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<>(HrEmployeeJobHistory.class)
                            .eq(HrEmployeeJobHistory::getEmployeeId, employeeId));

            HrParamSettingRespVo hrParamSettingRespVo = settingsResp.get(0);
            // 计算司龄
            Date nowDate = new Date();
            if (CollUtil.isNotEmpty(employeeJobHistories)) {
                String serviceYears = WorkAgeCalcUtil.calcWorkAge(
                        nowDate,
                        Integer.valueOf(hrParamSettingRespVo.getParamValue()),
                        employeeJobHistories
                );
                return BaseResult.ofSuccess(serviceYears);
            }
        }

        return BaseResult.ofSuccess(StrUtil.EMPTY);
    }

    public BaseResult<String> invitationComplete(Long employeeId) {
        HrEmployeeFileBase employee = getById(employeeId);
        if (ObjectUtil.isNull(employee)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }
        Long relationUserId = employee.getUserId();
        if (ObjectUtil.isNull(relationUserId)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_INVITATION);
        }

        // 消息推送
        SecurityUserInfo user = SecurityUtil.getUser();
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messageBodyParam.setContentParams(new Object[]{user.getRealName(), employee.getEmployeeCode()});
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(relationUserId));
        pushParam.setBodyParam(messageBodyParam);
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(
                new MessageJumpParamVo(employee.getId(), BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue(), employee.getEmployeeCode(), relationUserId));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.syncPushMessage(MessageKeyEnum.EMPLOYEE_IMPROVEMENT_INVITATION, pushParam);
        return BaseResult.ofSuccess();
    }

    /**
     * 创建用户 - 预校验
     *
     * @param employeeIds 选中的员工IDs
     * @return 校验结果
     */
    public BaseResult<List<String>> createUserCheck(List<Long> employeeIds) {
        if (CollUtil.isEmpty(employeeIds)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_SELECTED);
        }
        // 查询选中员工
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        Long orgId = currentUser.getOrgId();
        Long tenantId = currentUser.getTenantId();
        Set<Long> employeeIdSet = new LinkedHashSet<>(employeeIds);
        List<HrEmployeeFileBase> employees = getCurrentOrgEmployees(employeeIdSet, orgId);
        if (employees.size() != employeeIdSet.size()) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }
        Map<Long, HrEmployeeFileJob> jobMap = getEmployeeJobMap(employeeIdSet);
        Map<Long, HrEmployeeFileCredential> credentialMap = getEmployeeCredentialMap(employeeIdSet);
        Map<Long, String> skipEmployeeMap = new LinkedHashMap<>();
        Map<Long, SysAccount> matchedAccountMap = buildMatchedAccountMap(
                employees, jobMap, credentialMap, orgId, tenantId, skipEmployeeMap);
        int needCreateCount = calculateNeedCreateUsers(employees, skipEmployeeMap, matchedAccountMap, orgId, tenantId);
        if (needCreateCount > sysUserService.getRemainingUserCount(tenantId)) {
            return BaseResult.ofFail(UserErrorCode.USER_NUMBER_REACH_CEILING);
        }
        return BaseResult.ofSuccess(new ArrayList<>(skipEmployeeMap.values()));
    }

    /**
     * 基于员工批量创建用户
     *
     * @param employeeIds 选中的员工IDs
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> createUserFromEmployees(List<Long> employeeIds) {
        if (CollUtil.isEmpty(employeeIds)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_SELECTED);
        }
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        Long orgId = currentUser.getOrgId();
        Long tenantId = currentUser.getTenantId();

        // 查询选中员工
        Set<Long> employeeIdSet = new LinkedHashSet<>(employeeIds);
        List<HrEmployeeFileBase> employees = getCurrentOrgEmployees(employeeIdSet, orgId);
        if (employees.size() != employeeIdSet.size()) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }

        Map<Long, HrEmployeeFileJob> jobMap = getEmployeeJobMap(employeeIdSet);

        Map<Long, HrEmployeeFileCredential> credentialMap = getEmployeeCredentialMap(employeeIdSet);
        Map<Long, String> skipEmployeeMap = new LinkedHashMap<>();
        Map<Long, SysAccount> matchedAccountMap = buildMatchedAccountMap(
                employees, jobMap, credentialMap, orgId, tenantId, skipEmployeeMap);
        if (CollUtil.isEmpty(matchedAccountMap)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NO_CREATABLE_USER);
        }
        int needCreateCount = calculateNeedCreateUsers(employees, skipEmployeeMap, matchedAccountMap, orgId, tenantId);
        if (needCreateCount > sysUserService.getRemainingUserCount(tenantId)) {
            return BaseResult.ofFail(UserErrorCode.USER_NUMBER_REACH_CEILING);
        }
        // 查询默认角色
        SysRole defaultRole = sysRoleService.getRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE, orgId, tenantId);
        if (defaultRole == null) {
            return BaseResult.ofFail(UserErrorCode.DEFAULT_ROLE_NOT_FOUND);
        }

        Long currentUserId = currentUser.getUserId();
        String currentUserName = currentUser.getRealName();
        attendancePersonnel.lock(tenantId, orgId);
        // 逐个创建用户
        for (HrEmployeeFileBase emp : employees) {
            try {
                if (skipEmployeeMap.containsKey(emp.getId())) {
                    continue;
                }
                HrEmployeeFileJob employeeFileJob = jobMap.get(emp.getId());
                HrEmployeeFileCredential credential = credentialMap.get(emp.getId());
                SysAccount matchedAccount = matchedAccountMap.get(emp.getId());
                bindOrCreateUserForEmployee(emp, employeeFileJob, credential, matchedAccount,
                        defaultRole, orgId, tenantId, currentUserId, currentUserName);
            } catch (ServiceException e) {
                log.error("基于员工({})创建用户异常: {}", emp.getEmployeeName(), e.getMessage(), e);
                throw e;
            } catch (Exception e) {
                log.error("基于员工({})创建用户异常: {}", emp.getEmployeeName(), e.getMessage(), e);
                // 抛出带占位符的参数错误
                throw new ServiceException(UserErrorCode.CREATE_USER_FAILED, emp.getEmployeeName());
            }
        }
        attendancePersonnel.refresh(tenantId, orgId, employeeIdSet);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 批量删除员工档案
     * <p>删除档案的同时禁用员工关联的用户；阻断性校验统一由 {@link HrEmployeeFilePreCheckService} 提供</p>
     *
     * @param employeeIds 选中的员工IDs
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteEmployeeFiles(List<Long> employeeIds) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        attendancePersonnel.lock(simpleUser.getTenantId(), orgId);
        // 前置校验：员工存在性、在途单据、总经理禁用阻断
        BaseResult<Boolean> checkResult = employeeFilePreCheckService.preDeleteCheck(employeeIds);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        Set<Long> employeeIdSet = new LinkedHashSet<>(employeeIds);
        List<HrEmployeeFileBase> employees = getCurrentOrgEmployees(employeeIdSet, orgId);
        List<Long> relationUserIds = employees.stream().map(HrEmployeeFileBase::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toList());

        // 删除关联附件：个人资料挂员工ID，教育背景、资格证书、合同附件挂子表行ID
        Set<Long> fileObjIds = new HashSet<>(employeeIdSet);
        educationService.list(new LambdaQueryWrapper<HrEmployeeFileEducation>()
                        .in(HrEmployeeFileEducation::getEmployeeId, employeeIdSet)
                        .select(HrEmployeeFileEducation::getId))
                .forEach(v -> fileObjIds.add(v.getId()));
        certificateService.list(new LambdaQueryWrapper<HrEmployeeFileCertificate>()
                        .in(HrEmployeeFileCertificate::getEmployeeId, employeeIdSet)
                        .select(HrEmployeeFileCertificate::getId))
                .forEach(v -> fileObjIds.add(v.getId()));
        contractService.list(new LambdaQueryWrapper<HrEmployeeFileContract>()
                        .in(HrEmployeeFileContract::getEmployeeId, employeeIdSet)
                        .select(HrEmployeeFileContract::getId))
                .forEach(v -> fileObjIds.add(v.getId()));
        sysFileService.deleteFileByObjIds(fileObjIds);

        // 删除档案各关联信息
        employeeFileJobService.remove(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .in(HrEmployeeFileJob::getEmployeeId, employeeIdSet));
        employeeFileDeptPostService.remove(new LambdaQueryWrapper<HrEmployeeFileDeptPost>()
                .in(HrEmployeeFileDeptPost::getEmployeeId, employeeIdSet));
        familyContactService.remove(new LambdaQueryWrapper<HrEmployeeFileFamily>()
                .in(HrEmployeeFileFamily::getEmployeeId, employeeIdSet));
        emergencyService.remove(new LambdaQueryWrapper<HrEmployeeFileEmergency>()
                .in(HrEmployeeFileEmergency::getEmployeeId, employeeIdSet));
        educationService.remove(new LambdaQueryWrapper<HrEmployeeFileEducation>()
                .in(HrEmployeeFileEducation::getEmployeeId, employeeIdSet));
        workExpService.remove(new LambdaQueryWrapper<HrEmployeeFileWorkExp>()
                .in(HrEmployeeFileWorkExp::getEmployeeId, employeeIdSet));
        certificateService.remove(new LambdaQueryWrapper<HrEmployeeFileCertificate>()
                .in(HrEmployeeFileCertificate::getEmployeeId, employeeIdSet));
        contractService.remove(new LambdaQueryWrapper<HrEmployeeFileContract>()
                .in(HrEmployeeFileContract::getEmployeeId, employeeIdSet));
        bankService.remove(new LambdaQueryWrapper<HrEmployeeFileBank>()
                .in(HrEmployeeFileBank::getEmployeeId, employeeIdSet));
        credentialService.remove(new LambdaQueryWrapper<HrEmployeeFileCredential>()
                .in(HrEmployeeFileCredential::getEmployeeId, employeeIdSet));
        // 任职履历
        jobHistoryService.remove(new LambdaUpdateWrapper<HrEmployeeJobHistory>()
                .in(HrEmployeeJobHistory::getEmployeeId, employeeIdSet));

        // 删除档案主表
        removeByIds(employeeIdSet);

        // 禁用关联用户：复用用户启停流程（状态与离职日期更新、默认组织切换、电子签名与登录认证清理、销售配额事件）
        if (CollUtil.isNotEmpty(relationUserIds)) {
            EnableOrDisableReqVo reqVo = new EnableOrDisableReqVo();
            reqVo.setIdList(relationUserIds);
            reqVo.setStatus(EnableDisableEnum.DISABLE.getValue());
            BaseResult<Integer> disableResult = sysUserExpansionService.enableOrDisable(reqVo);
            if (!disableResult.isSuccess()) {
                throw new ServiceException(disableResult.errorCode(), disableResult.getArgs());
            }
        }
        // 档案删除后从考勤快照定位原成员，同事务更新当前及未来考勤归属。
        attendancePersonnel.refresh(simpleUser.getTenantId(), orgId, employeeIdSet);
        return BaseResult.ofSuccess(true);
    }

    private void validateEmployeeCreateUserIdentityInfo(HrEmployeeFileBase emp, HrEmployeeFileCredential credential) {
        String credentialNumber = credential == null ? null : credential.getIdNo();
        if (CharSequenceUtil.isBlank(credentialNumber)
                || CharSequenceUtil.isBlank(emp.getPersonalEmail())
                || CharSequenceUtil.isBlank(emp.getPhone())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_INFO_INCOMPLETE_FOR_CREATE_USER);
        }
    }

    private List<HrEmployeeFileBase> getCurrentOrgEmployees(Set<Long> employeeIds, Long orgId) {
        return list(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .in(HrEmployeeFileBase::getId, employeeIds)
                .eq(HrEmployeeFileBase::getOrgId, orgId));
    }

    private Map<Long, HrEmployeeFileJob> getEmployeeJobMap(Set<Long> employeeIds) {
        List<HrEmployeeFileJob> jobList = employeeFileJobService.list(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .in(HrEmployeeFileJob::getEmployeeId, employeeIds));
        return jobList.stream()
                .collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId, v -> v, (a, b) -> a));
    }

    private Map<Long, HrEmployeeFileCredential> getEmployeeCredentialMap(Set<Long> employeeIds) {
        List<HrEmployeeFileCredential> credentialList = credentialService.list(new LambdaQueryWrapper<HrEmployeeFileCredential>()
                .in(HrEmployeeFileCredential::getEmployeeId, employeeIds));
        if (CollUtil.isEmpty(credentialList)) {
            return new HashMap<>();
        }
        return credentialList.stream()
                .collect(Collectors.toMap(HrEmployeeFileCredential::getEmployeeId, v -> v, (a, b) -> a));
    }

    private void validateEmployeeForCreateUser(HrEmployeeFileBase emp, HrEmployeeFileJob job,
                                               HrEmployeeFileCredential credential) {
        if (job == null || !isValidStatusForCreateUser(job.getEmployeeStatus())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_STATUS_ERROR);
        }
        validateEmployeeCreateUserIdentityInfo(emp, credential);
    }

    private Map<Long, SysAccount> buildMatchedAccountMap(List<HrEmployeeFileBase> employees,
                                                         Map<Long, HrEmployeeFileJob> jobMap,
                                                         Map<Long, HrEmployeeFileCredential> credentialMap,
                                                         Long orgId, Long tenantId,
                                                         Map<Long, String> skipEmployeeMap) {
        Map<Long, SysAccount> matchedAccountMap = new HashMap<>();
        for (HrEmployeeFileBase emp : employees) {
            if (emp.getUserId() != null) {
                skipEmployeeMap.put(emp.getId(), emp.getEmployeeName());
                continue;
            }
            HrEmployeeFileJob job = jobMap.get(emp.getId());
            HrEmployeeFileCredential credential = credentialMap.get(emp.getId());
            validateEmployeeForCreateUser(emp, job, credential);
            List<SysAccount> matchedAccounts = findMatchedAccounts(emp, credential);
            if (matchedAccounts.size() > 1) {
                log.warn("employee create user matched multiple accounts, employeeId={}, accountIds={}",
                        emp.getId(),
                        matchedAccounts.stream().map(SysAccount::getAccountId).collect(Collectors.toList()));
                skipEmployeeMap.put(emp.getId(), emp.getEmployeeName());
                continue;
            }
            SysAccount matchedAccount = matchedAccounts.stream().findFirst().orElse(null);
            if (matchedAccount != null) {
                SysUser existingUser = getCurrentOrgUserByAccount(matchedAccount.getAccountId(), orgId, tenantId);
                if (existingUser != null && isUserLinkedToOtherEmployee(existingUser.getUserId(), emp.getId(), orgId)) {
                    skipEmployeeMap.put(emp.getId(), emp.getEmployeeName());
                    continue;
                }
            }
            matchedAccountMap.put(emp.getId(), matchedAccount);
        }
        return matchedAccountMap;
    }

    private int calculateNeedCreateUsers(List<HrEmployeeFileBase> employees,
                                         Map<Long, String> skipEmployeeMap,
                                         Map<Long, SysAccount> matchedAccountMap,
                                         Long orgId, Long tenantId) {
        int needCreateCount = 0;
        for (HrEmployeeFileBase emp : employees) {
            if (skipEmployeeMap.containsKey(emp.getId())) {
                continue;
            }
            SysAccount matchedAccount = matchedAccountMap.get(emp.getId());
            if (matchedAccount == null
                    || getCurrentOrgUserByAccount(matchedAccount.getAccountId(), orgId, tenantId) == null) {
                needCreateCount++;
            }
        }
        return needCreateCount;
    }

    private List<SysAccount> findMatchedAccounts(HrEmployeeFileBase emp, HrEmployeeFileCredential credential) {
        Map<Long, SysAccount> matchedAccountMap = new HashMap<>();
        if (Objects.nonNull(credential) && StrUtil.isNotEmpty(credential.getIdNo())) {
            addMatchedAccounts(matchedAccountMap, findAccountsByIdCardNumber(credential.getIdNo()));
        }
        addMatchedAccounts(matchedAccountMap, findAccountsByEmail(emp.getPersonalEmail()));
        addMatchedAccounts(matchedAccountMap, findAccountsByPhone(emp.getPhone()));
        return new ArrayList<>(matchedAccountMap.values());
    }

    private List<SysAccount> findAccountsByIdCardNumber(String idCardNumber) {
        if (CharSequenceUtil.isBlank(idCardNumber)) {
            return Collections.emptyList();
        }
        return sysAccountService.list(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysAccount::getAccountSource, AccountSourceEnum.REGISTER.getValue())
                .eq(SysAccount::getIdCardNumber, idCardNumber));
    }

    private List<SysAccount> findAccountsByEmail(String email) {
        if (CharSequenceUtil.isBlank(email)) {
            return Collections.emptyList();
        }
        return sysAccountService.list(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysAccount::getAccountSource, AccountSourceEnum.REGISTER.getValue())
                .eq(SysAccount::getAccountEmail, email));
    }

    private List<SysAccount> findAccountsByPhone(String phone) {
        if (CharSequenceUtil.isBlank(phone)) {
            return Collections.emptyList();
        }
        return sysAccountService.list(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysAccount::getAccountSource, AccountSourceEnum.REGISTER.getValue())
                .eq(SysAccount::getAccountPhone, phone));
    }

    private void addMatchedAccounts(Map<Long, SysAccount> matchedAccountMap, List<SysAccount> accounts) {
        if (CollUtil.isEmpty(accounts)) {
            return;
        }
        for (SysAccount account : accounts) {
            if (account != null && account.getAccountId() != null) {
                matchedAccountMap.put(account.getAccountId(), account);
            }
        }
    }

    private void bindOrCreateUserForEmployee(HrEmployeeFileBase emp, HrEmployeeFileJob job,
                                             HrEmployeeFileCredential credential, SysAccount matchedAccount,
                                             SysRole defaultRole, Long orgId, Long tenantId,
                                             Long currentUserId, String currentUserName) {
        SysRegisterVo registerVo = buildEmployeeRegisterVo(emp, job, credential);
        SysAccount account = matchedAccount;
        if (account == null) {
            account = sysAccountService.createAccount(registerVo, currentUserId, currentUserName);
        }
        SysUser existingUser = getCurrentOrgUserByAccount(account.getAccountId(), orgId, tenantId);
        if (existingUser != null) {
            ensureUserNotLinkedToOtherEmployee(existingUser.getUserId(), emp.getId(), orgId);
            bindEmployeeToUser(emp.getId(), existingUser.getUserId(), orgId);
            return;
        }
        applyJobContactToRegister(registerVo, job);
        BaseResult<SysUser> createResult = sysUserService.createUser(
                registerVo, account, orgId, tenantId, currentUserId, currentUserName);
        if (!createResult.isSuccess() || createResult.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(createResult.getCode(), createResult.getMsg()));
        }
        SysUser newUser = createResult.getData();
        if (Objects.equals(account.getAccountStatus(), EnableDisableEnum.DISABLE.getValue())) {
            sysUserService.update(new LambdaUpdateWrapper<SysUser>()
                    .eq(SysUser::getUserId, newUser.getUserId())
                    .set(SysUser::getUserStatus, EnableDisableEnum.DISABLE.getValue()));
            newUser.setUserStatus(EnableDisableEnum.DISABLE.getValue());
        }
        sysUserService.saveUserRoleDeptPost(newUser.getUserId(), tenantId, defaultRole.getRoleId(), null, null);
        bindEmployeeToUser(emp.getId(), newUser.getUserId(), orgId);
    }

    private SysRegisterVo buildEmployeeRegisterVo(HrEmployeeFileBase emp, HrEmployeeFileJob job,
                                                  HrEmployeeFileCredential credential) {
        SysRegisterVo registerVo = new SysRegisterVo();
        registerVo.setNeedSync(false);
        registerVo.setName(emp.getEmployeeName());
        registerVo.setUserEnName(emp.getEnglishName());
        registerVo.setUserNo(emp.getEmployeeJobNumber());
        registerVo.setPhone(emp.getPhone());
        registerVo.setEmail(emp.getPersonalEmail());
        if (job != null) {
            registerVo.setHireDate(job.getEntryDate());
        }
        if (credential != null) {
            registerVo.setIdCardNumber(credential.getIdNo());
        }
        if (StrUtil.isNotEmpty(emp.getGender())) {
            registerVo.setSex(Integer.valueOf(emp.getGender()));
        }
        return registerVo;
    }

    private void applyJobContactToRegister(SysRegisterVo registerVo, HrEmployeeFileJob job) {
        if (job == null) {
            registerVo.setPhone(null);
            registerVo.setEmail(null);
            return;
        }
        registerVo.setPhone(job.getWorkPhone());
        registerVo.setEmail(job.getWorkEmail());
    }

    private SysUser getCurrentOrgUserByAccount(Long accountId, Long orgId, Long tenantId) {
        List<SysUser> users = sysUserService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getAccountId, accountId)
                .eq(SysUser::getOrgId, orgId)
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(users)) {
            return null;
        }
        if (users.size() > 1) {
            log.warn("账号在当前组织命中多个未删除用户, accountId={}, orgId={}, userIds={}",
                    accountId, orgId, users.stream().map(SysUser::getUserId).toList());
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_USER_ALREADY_LINKED);
        }
        return users.get(0);
    }

    private void ensureUserNotLinkedToOtherEmployee(Long userId, Long currentEmployeeId, Long orgId) {
        if (isUserLinkedToOtherEmployee(userId, currentEmployeeId, orgId)) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_USER_ALREADY_LINKED);
        }
    }

    private boolean isUserLinkedToOtherEmployee(Long userId, Long currentEmployeeId, Long orgId) {
        Long linkedCount = count(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getUserId, userId)
                .eq(HrEmployeeFileBase::getOrgId, orgId)
                .ne(HrEmployeeFileBase::getId, currentEmployeeId));
        return linkedCount > 0;
    }

    private void bindEmployeeToUser(Long employeeId, Long userId, Long orgId) {
        update(new LambdaUpdateWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getId, employeeId)
                .eq(HrEmployeeFileBase::getOrgId, orgId)
                .set(HrEmployeeFileBase::getUserId, userId));
    }

    /**
     * 判断员工状态是否可以创建用户（试用期=1 或 已转正=2）
     */
    private boolean isValidStatusForCreateUser(Integer employeeStatus) {
        return Objects.equals(employeeStatus, 1) || Objects.equals(employeeStatus, 2);
    }

    /**
     * 用户和组织关系提交后，在已有线程池中创建员工档案。
     *
     * @param event 用户建档事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserEmployeeCreate(UserEmployeeCreateEvent event) {
        UserEmployeeSyncDTO dto = event.getSyncDTO();
        try {
            threadPoolTaskExecutor.execute(() -> createEmployeeWithOrganizationContext(dto));
        } catch (RuntimeException exception) {
            log.error("提交用户建档任务失败，userId={}，orgId={}", dto.getUserId(), dto.getOrgId(), exception);
        }
    }

    private void createEmployeeWithOrganizationContext(UserEmployeeSyncDTO dto) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        ThreadTokenStoreStrategy tokens = ThreadTokenStoreStrategy.getInstance();
        String previousToken = tokens.getCurrentRequest();
        SecurityUserInfo operator = new SecurityUserInfo();
        operator.setTenantId(dto.getTenantId());
        operator.setOrgId(dto.getOrgId());
        operator.setUserId(-1L);
        operator.setRealName("系统");
        try {
            // 公共线程池的请求令牌优先于安全上下文，建档按事件中的目标组织执行。
            tokens.clearContext();
            HuakeSecurityContextHolder.setContext(operator);
            selfService.createEmployeeFromUser(dto);
        } catch (RuntimeException exception) {
            log.error("异步创建员工档案失败，userId={}，orgId={}", dto.getUserId(), dto.getOrgId(), exception);
        } finally {
            if (CharSequenceUtil.isNotBlank(previousToken)) {
                tokens.setCurrentRequest(previousToken);
            }
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onUserEmployeeUpdate(UserEmployeeUpdateEvent event) {
        UserEmployeeSyncDTO dto = event.getSyncDTO();
        try {
            syncEmployeeFromUser(dto);
        } catch (Exception e) {
            Long userId = dto == null ? null : dto.getUserId();
            log.error("handle user employee update event failed, userId={}: {}", userId, e.getMessage(), e);
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException(e);
        }
    }

    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onAccountSync(AccountSyncEvent event) {
        try {
            UserEmployeeSyncDTO dto = event.getSyncDTO();
            if (dto == null || dto.getUserId() == null) {
                return;
            }
            if (CollUtil.isEmpty(dto.getChangedFields())) {
                log.warn("skip onAccountSync because changedFields missing, syncSource={}, userId={}, accountId={}",
                        dto.getSyncSource(), dto.getUserId(), dto.getAccountId());
                return;
            }
            HrEmployeeFileBase emp = getEmployeeByUserId(dto.getUserId());
            if (emp == null) {
                return;
            }
            // 更新 Base：姓名、英文名、性别、联系电话、联系邮箱
            boolean updateEmployeeName = hasChangedField(dto, "employeeName");
            boolean updateEnglishName = hasChangedField(dto, "englishName");
            boolean updatePhone = hasChangedField(dto, "phone");
            boolean updatePersonalEmail = hasChangedField(dto, "personalEmail");
            boolean updateGender = hasChangedField(dto, "gender");
            if (updateEmployeeName || updateEnglishName || updatePhone || updatePersonalEmail || updateGender) {
                LambdaUpdateWrapper<HrEmployeeFileBase> baseUpdate = new LambdaUpdateWrapper<>();
                baseUpdate.eq(HrEmployeeFileBase::getId, emp.getId())
                        .set(updateEmployeeName, HrEmployeeFileBase::getEmployeeName, dto.getRealName())
                        .set(updateEnglishName, HrEmployeeFileBase::getEnglishName, dto.getEnglishName())
                        .set(updatePhone, HrEmployeeFileBase::getPhone, dto.getAccountPhone())
                        .set(updatePersonalEmail, HrEmployeeFileBase::getPersonalEmail, dto.getAccountEmail())
                        .set(updateGender, HrEmployeeFileBase::getGender, dto.getGender());
                update(baseUpdate);
            }
            if (hasChangedField(dto, "credentialNumber")) {
                syncCredentialFromAccount(emp.getId(), dto.getIdNo());
            }
            log.info("account sync event handled, userId={}", dto.getUserId());
        } catch (Exception e) {
            log.error("handle account sync event failed: {}", e.getMessage(), e);
        }
    }

    private void syncCredentialFromAccount(Long employeeId, String credentialNumber) {
        HrEmployeeFileCredential credential = credentialService.getOne(
                new LambdaQueryWrapper<HrEmployeeFileCredential>()
                        .eq(HrEmployeeFileCredential::getEmployeeId, employeeId));
        if (credential != null) {
            LambdaUpdateWrapper<HrEmployeeFileCredential> credUpdate = new LambdaUpdateWrapper<>();
            credUpdate.eq(HrEmployeeFileCredential::getId, credential.getId())
                    .set(HrEmployeeFileCredential::getIdNo, credentialNumber)
                    .set(StrUtil.isNotBlank(credentialNumber), HrEmployeeFileCredential::getIdType, 1);
            credentialService.update(credUpdate);
        }
    }

    private HrEmployeeFileBase getEmployeeByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getUserId, userId)
                .last("LIMIT 1"));
    }

    private HrEmployeeFileJob getEmployeeJob(Long employeeId) {
        if (employeeId == null) {
            return null;
        }
        return employeeFileJobService.getOne(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .eq(HrEmployeeFileJob::getEmployeeId, employeeId)
                .last("LIMIT 1"));
    }

    private UserEmployeeSyncDTO buildCreateSyncDTO(SysUser user, SysAccount account, String syncSource) {
        UserEmployeeSyncDTO dto = new UserEmployeeSyncDTO();
        dto.setUserId(user.getUserId());
        dto.setAccountId(account.getAccountId());
        dto.setOrgId(user.getOrgId());
        dto.setTenantId(user.getTenantId());
        dto.setRealName(user.getRealName());
        dto.setEnglishName(user.getUserEnName());
        dto.setUserNo(user.getUserNo());
        dto.setHireDate(user.getHireDate());
        dto.setWorkPhone(user.getPhoneNumber());
        dto.setWorkEmail(user.getUserEmail());
        dto.setAccountPhone(account.getAccountPhone());
        dto.setAccountEmail(account.getAccountEmail());
        dto.setIdNo(account.getIdCardNumber());
        dto.setSyncSource(syncSource);
        if (account.getIdCardSex() != null) {
            dto.setGender(String.valueOf(account.getIdCardSex()));
        }
        return dto;
    }

    private void syncEmployeeFromUser(UserEmployeeSyncDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            return;
        }
        if (CollUtil.isEmpty(dto.getChangedFields())) {
            log.warn("skip syncEmployeeFromUser because changedFields missing, syncSource={}, userId={}",
                    dto.getSyncSource(), dto.getUserId());
            return;
        }
        boolean syncMainDept = hasChangedField(dto, "deptId") && dto.getDeptId() != null;
        HrEmployeeFileBase emp = getOne(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getUserId, dto.getUserId())
                .eq(HrEmployeeFileBase::getOrgId, dto.getOrgId())
                .eq(HrEmployeeFileBase::getTenantId, dto.getTenantId())
                .last(syncMainDept ? "LIMIT 1 FOR SHARE" : "LIMIT 1"));
        if (emp == null) {
            return;
        }
        // 首次补部门的发布方已在更新用户前取得组织锁。
        if (hasChangedField(dto, "entryDate") && !syncMainDept) {
            attendancePersonnel.lock(emp.getTenantId(), emp.getOrgId());
        }
        boolean updateEmployeeName = hasChangedField(dto, "employeeName");
        boolean updateEnglishName = hasChangedField(dto, "englishName");
        boolean updateEmployeeJobNumber = hasChangedField(dto, "employeeJobNumber");
        if (updateEmployeeName || updateEnglishName || updateEmployeeJobNumber) {
            LambdaUpdateWrapper<HrEmployeeFileBase> baseUpdate = new LambdaUpdateWrapper<>();
            baseUpdate.eq(HrEmployeeFileBase::getId, emp.getId())
                    .set(updateEmployeeName, HrEmployeeFileBase::getEmployeeName, dto.getRealName())
                    .set(updateEnglishName, HrEmployeeFileBase::getEnglishName, dto.getEnglishName())
                    .set(updateEmployeeJobNumber, HrEmployeeFileBase::getEmployeeJobNumber, dto.getUserNo());
            update(baseUpdate);
        }

        boolean mainDeptChanged = syncMainDept && syncEmployeeMainDept(emp, dto.getDeptId(), dto.getPostId());
        boolean entryDateChanged = syncEmployeeJobFromUser(emp, dto);
        if (mainDeptChanged || entryDateChanged) {
            attendancePersonnel.refresh(emp.getTenantId(), emp.getOrgId(), List.of(emp.getId()), entryDateChanged);
        }
    }

    /**
     * 同步用户调整的任职字段并返回入职日期是否实际改变。
     */
    private boolean syncEmployeeJobFromUser(HrEmployeeFileBase emp, UserEmployeeSyncDTO dto) {
        boolean updateEntryDate = hasChangedField(dto, "entryDate");
        boolean updateWorkPhone = hasChangedField(dto, "workPhone");
        boolean updateWorkEmail = hasChangedField(dto, "workEmail");
        if (!updateEntryDate && !updateWorkPhone && !updateWorkEmail) {
            return false;
        }
        HrEmployeeFileJob job = getEmployeeJob(emp.getId());
        if (job == null) {
            return false;
        }
        LambdaUpdateWrapper<HrEmployeeFileJob> jobUpdate = new LambdaUpdateWrapper<>();
        jobUpdate.eq(HrEmployeeFileJob::getEmployeeId, job.getEmployeeId())
                .set(updateEntryDate, HrEmployeeFileJob::getEntryDate, dto.getHireDate())
                .set(updateWorkPhone, HrEmployeeFileJob::getWorkPhone, dto.getWorkPhone())
                .set(updateWorkEmail, HrEmployeeFileJob::getWorkEmail, dto.getWorkEmail());
        employeeFileJobService.update(jobUpdate);
        boolean entryDateChanged = updateEntryDate && !Objects.equals(job.getEntryDate(), dto.getHireDate());
        if (entryDateChanged) {
            HrEmployeeJobHistory history = jobHistoryService.getLatestHistory(emp.getId());
            if (history != null && Integer.valueOf(1).equals(history.getStatus())) {
                history.setEntryDate(dto.getHireDate());
                jobHistoryService.updateById(history);
            }
        }
        return entryDateChanged;
    }

    /**
     * 将首次同步的部门和岗位设为主任职，保留员工其他部门岗位明细。
     */
    private boolean syncEmployeeMainDept(HrEmployeeFileBase employee, Long deptId, Long postId) {
        List<HrEmployeeFileDeptPost> assignments = employeeFileDeptPostService.list(
                new LambdaQueryWrapper<HrEmployeeFileDeptPost>()
                        .eq(HrEmployeeFileDeptPost::getEmployeeId, employee.getId())
                        .eq(HrEmployeeFileDeptPost::getOrgId, employee.getOrgId())
                        .eq(HrEmployeeFileDeptPost::getTenantId, employee.getTenantId())
                        .orderByDesc(HrEmployeeFileDeptPost::getIsMain)
                        .orderByAsc(HrEmployeeFileDeptPost::getId)
                        .last("FOR UPDATE"));
        HrEmployeeFileDeptPost target = assignments.stream().filter(item -> deptId.equals(item.getDeptId()))
                .findFirst().orElse(null);
        if (target != null && Boolean.TRUE.equals(target.getIsMain())
                && (postId == null || Objects.equals(postId, target.getPostId()))
                && assignments.stream().filter(item -> Boolean.TRUE.equals(item.getIsMain())).count() == 1) {
            return false;
        }
        employeeFileDeptPostService.update(new LambdaUpdateWrapper<HrEmployeeFileDeptPost>()
                .eq(HrEmployeeFileDeptPost::getEmployeeId, employee.getId())
                .eq(HrEmployeeFileDeptPost::getOrgId, employee.getOrgId())
                .eq(HrEmployeeFileDeptPost::getTenantId, employee.getTenantId())
                .eq(HrEmployeeFileDeptPost::getIsMain, Boolean.TRUE)
                .set(HrEmployeeFileDeptPost::getIsMain, Boolean.FALSE));

        boolean saved;
        if (target == null) {
            HrEmployeeFileDeptPost mainDept = new HrEmployeeFileDeptPost();
            mainDept.setEmployeeId(employee.getId());
            mainDept.setDeptId(deptId);
            mainDept.setPostId(postId);
            mainDept.setIsMain(Boolean.TRUE);
            mainDept.setOrgId(employee.getOrgId());
            mainDept.setTenantId(employee.getTenantId());
            saved = employeeFileDeptPostService.save(mainDept);
        } else {
            saved = employeeFileDeptPostService.update(new LambdaUpdateWrapper<HrEmployeeFileDeptPost>()
                    .eq(HrEmployeeFileDeptPost::getId, target.getId())
                    .set(postId != null, HrEmployeeFileDeptPost::getPostId, postId)
                    .set(HrEmployeeFileDeptPost::getIsMain, Boolean.TRUE));
        }
        if (!saved) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_UPDATE_PARAM_ERROR);
        }
        return true;
    }

    private boolean isValidCreateSyncDTO(UserEmployeeSyncDTO dto) {
        return dto != null
                && dto.getUserId() != null
                && dto.getAccountId() != null
                && dto.getOrgId() != null
                && dto.getTenantId() != null;
    }

    private void checkEmployeeDuplicateBeforeCreateFromUser(UserEmployeeSyncDTO dto) {
        if (sysUserService.hasEmployeeArchiveByIdentity(dto.getOrgId(), dto.getTenantId(), dto.getAccountPhone())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_USER_MATCHED);
        }
    }

    /**
     * 在独立事务内创建档案及任职信息，然后同步人员考勤归属。
     *
     * @param dto 用户建档信息
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void createEmployeeFromUser(UserEmployeeSyncDTO dto) {
        if (!isValidCreateSyncDTO(dto)) {
            log.warn("skip createEmployeeFromUser because dto incomplete, syncSource={}, userId={}, accountId={}, orgId={}, tenantId={}",
                    dto == null ? null : dto.getSyncSource(),
                    dto == null ? null : dto.getUserId(),
                    dto == null ? null : dto.getAccountId(),
                    dto == null ? null : dto.getOrgId(),
                    dto == null ? null : dto.getTenantId());
            return;
        }
        // 在同一组织锁内核对关联档案，避免重复事件同时通过判重。
        attendancePersonnel.lock(dto.getTenantId(), dto.getOrgId());
        Long existCount = baseMapper.countEmployeeByUserId(dto.getUserId(), dto.getOrgId(), dto.getTenantId());
        if (existCount > 0) {
            log.info("employee already linked, skip create, userId={}", dto.getUserId());
            return;
        }

        // 按联系电话判重
        checkEmployeeDuplicateBeforeCreateFromUser(dto);
        long employeeId = IdWorker.getId();

        HrEmployeeFileBase empBase = new HrEmployeeFileBase();
        empBase.setId(employeeId);
        empBase.setUserId(dto.getUserId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_FILE,
                BizSourceBillTypeEnum.EMPLOYEE_FILE, empBase.getId(), null, dto.getOrgId(), dto.getTenantId());
        empBase.setEmployeeCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        empBase.setEmployeeJobNumber(dto.getUserNo());
        empBase.setEmployeeName(dto.getRealName());
        empBase.setEnglishName(dto.getEnglishName());
        empBase.setPhone(dto.getAccountPhone());
        empBase.setPersonalEmail(dto.getAccountEmail());
        empBase.setGender(dto.getGender());
        empBase.setOrgId(dto.getOrgId());
        empBase.setTenantId(dto.getTenantId());
        save(empBase);

        HrEmployeeFileJob empJob = new HrEmployeeFileJob();
        empJob.setEmployeeId(employeeId);
        empJob.setWorkPhone(dto.getWorkPhone());
        empJob.setWorkEmail(dto.getWorkEmail());
        empJob.setEntryDate(dto.getHireDate());
        empJob.setEmployeeStatus(HrEmploymentStatusEnum.REGULAR.getVal());
        empJob.setOrgId(dto.getOrgId());
        empJob.setTenantId(dto.getTenantId());
        employeeFileJobService.save(empJob);
        if (Objects.nonNull(dto.getHireDate())) {
            jobHistoryService.addEmployeeJobHistory(empJob);
        }
        if (dto.getDeptId() != null) {
            HrEmployeeFileDeptPost deptPost = new HrEmployeeFileDeptPost();
            deptPost.setEmployeeId(employeeId);
            deptPost.setDeptId(dto.getDeptId());
            deptPost.setPostId(dto.getPostId());
            deptPost.setIsMain(Boolean.TRUE);
            deptPost.setOrgId(dto.getOrgId());
            deptPost.setTenantId(dto.getTenantId());
            employeeFileDeptPostService.save(deptPost);
        }
        HrEmployeeFileCredential employeeFileCredential = new HrEmployeeFileCredential();
        employeeFileCredential.setId(IdWorker.getId());
        employeeFileCredential.setEmployeeId(employeeId);
        employeeFileCredential.setIdNo(dto.getIdNo());
        employeeFileCredential.setIdType(StrUtil.isNotBlank(dto.getIdNo()) ? HrEmployeeIdCardTypeEnum.ID_CARD.getCode() : null);
        employeeFileCredential.setOrgId(dto.getOrgId());
        employeeFileCredential.setTenantId(dto.getTenantId());
        credentialService.save(employeeFileCredential);

        HrEmployeeFileBank bank = new HrEmployeeFileBank();
        bank.setEmployeeId(employeeId);
        bank.setOrgId(dto.getOrgId());
        bank.setTenantId(dto.getTenantId());
        bankService.save(bank);

        HrEmployeeFileEmergency emergency = new HrEmployeeFileEmergency();
        emergency.setEmployeeId(employeeId);
        emergency.setOrgId(dto.getOrgId());
        emergency.setTenantId(dto.getTenantId());
        emergencyService.save(emergency);

        log.info("create employee from user success, userId={}, employeeId={}", dto.getUserId(), employeeId);
        attendancePersonnel.refresh(dto.getTenantId(), dto.getOrgId(), List.of(employeeId));
    }

    private boolean hasChangedField(UserEmployeeSyncDTO dto, String... fieldNames) {
        if (dto == null || CollUtil.isEmpty(dto.getChangedFields())) {
            return false;
        }
        for (String fieldName : fieldNames) {
            if (dto.getChangedFields().contains(fieldName)) {
                return true;
            }
        }
        return false;
    }

    public void batchInitEmployeeFromUsers(Long userId) {
        List<SysUser> allUsers;
        if (Objects.nonNull(userId)) {
            allUsers = sysUserService.getBaseMapper().getUserByIds(Collections.singletonList(userId));
        } else {
            allUsers = sysUserService.getBaseMapper().selectAllUser();
        }
        if (CollUtil.isEmpty(allUsers)) {
            log.info("no active user needs employee init");
            return;
        }
        List<Long> existUserIds = baseMapper.getEmployeeUserIds();
        List<SysUser> needCreateUsers = allUsers.stream()
                .filter(u -> !existUserIds.contains(u.getUserId()))
                .toList();
        if (CollUtil.isEmpty(needCreateUsers)) {
            log.info("all users already linked to employees");
            return;
        }
        List<Long> accountIds = needCreateUsers.stream()
                .map(SysUser::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, SysAccount> accountMap = CollUtil.isEmpty(accountIds)
                ? Collections.emptyMap()
                : sysAccountService.getAccountsByIdsIgnoreTenant(accountIds).stream()
                .collect(Collectors.toMap(SysAccount::getAccountId, account -> account, (left, right) -> left));
        log.info("batch init employees from users, totalUsers={}, needCreate={}", allUsers.size(), needCreateUsers.size());

        for (SysUser user : needCreateUsers) {
            try {
                SysAccount account = accountMap.get(user.getAccountId());
                if (account == null) {
                    log.warn("skip batch init because account missing, userId={}", user.getUserId());
                    continue;
                }
                selfService.createEmployeeFromUser(buildCreateSyncDTO(user, account, "USER_TO_HR_BATCH_INIT"));
            } catch (Exception e) {
                log.error("batch init employee failed, userId={}: {}", user.getUserId(), e.getMessage(), e);
                return;
            }
        }
    }

    public List<Long> checkEmployeeIsMySubordinate(Long employeeId, Long orgId) {
        return baseMapper.getMyAllSubordinates(employeeId, orgId);
    }

    public BaseResult<Object> employeeImport(MultipartFile file, Integer duplicateHandlingMode) throws IOException {
        // 开启进度条任务
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();

        // 声明导入参数对象（sheet1）
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setClazz(HrEmployeeImportDataVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setSheetNo(0);
        importVo.setFileName(file.getOriginalFilename());

        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());

        // 读取excel中的数据进对象
        List<HrEmployeeImportDataVo> dataList = ExcelImportUtil.read(inputStream, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "employee", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        //拿到锁就执行
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                // 开启事务
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                // 设置用户信息
                HuakeSecurityContextHolder.setContext(user);
                // 设置语言
                UserLocaleContextHolder.setLocale(locale);
                try {
                    selfService.doExcelEmployeeImport(dataList, importProcess, irList, user, importMessageMap, duplicateHandlingMode);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (ServiceException e) {
                    log.error("员工档案导入异常：{}", e.toString());
                    transactionManager.rollback(status);
                    irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    // 设置错误文件
                    writeErrorExcel(user, file, importProcess, bos);
                } catch (Exception e) {
                    log.error("员工档案导入异常：{}", e.toString());
                    transactionManager.rollback(status);
                    throw new ServiceException(e);
                } finally {
                    // 释放锁
                    RedisUtil.unlock(processKey, 1);
                    log.info("员工档案导入: 锁释放:{}", processKey);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            log.info("员工档案导入: 锁被占用");
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doExcelEmployeeImport(List<HrEmployeeImportDataVo> dataList,
                                      ImportProcess importProcess,
                                      List<ImportValidatorResult> irList,
                                      SecurityUserInfo user,
                                      Map<String, String> importMessageMap,
                                      Integer duplicateHandlingMode) {
        // 实时滚动信息--数据检测中
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        importProcess.setProcessWithResult(5, irList);
        importProgressService.setProgress(importProcess);

        // 数据校验
        verifyDataList(dataList, irList, importProcess, user, importMessageMap, duplicateHandlingMode);

        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResults = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue()
                            && Objects.nonNull(i.getRowNumber())).toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResults.size()));
            importProcess.setProcessWithResult(20, irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_IMPORT_FAILED);
        }

        // 数据导入
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DATA_VALIDATED_COMPLETE_START_IMPORT), dataList.size()));
        importProcess.setProcessWithResult(65, irList);
        importProgressService.setProgress(importProcess);

        // 数据入库
        if (CollUtil.isNotEmpty(dataList)) {
            selfService.doDataInsert(dataList, importProcess, irList, user, importMessageMap);
        }
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doDataInsert(List<HrEmployeeImportDataVo> dataList,
                             ImportProcess importProcess,
                             List<ImportValidatorResult> irList,
                             SecurityUserInfo user,
                             Map<String, String> importMessageMap) {

        attendancePersonnel.lock(user.getTenantId(), user.getOrgId());

        double process = 20;
        double div = NumberUtil.div(60, dataList.size(), NumberConstants.FIVE);
        // ====== 新增数据列表 ======
        List<HrEmployeeFileBase> insertBaseList = new ArrayList<>();
        List<HrEmployeeFileJob> insertJobList = new ArrayList<>();
        List<HrEmployeeJobHistory> insertJobHistoryList = new ArrayList<>();
        List<HrEmployeeFileDeptPost> insertDeptPostList = new ArrayList<>();
        List<HrEmployeeFileCredential> insertCredentialList = new ArrayList<>();
        List<HrEmployeeFileBank> insertBankList = new ArrayList<>();
        List<HrEmployeeFileEmergency> insertEmergencyList = new ArrayList<>();
        List<HrEmployeeFileEducation> insertEducationList = new ArrayList<>();
        List<HrEmployeeFileWorkExp> insertWorkExpList = new ArrayList<>();
        List<HrEmployeeFileContract> insertContractList = new ArrayList<>();
        // ====== 更新数据列表删除（覆盖导入） ======
        List<Long> deleteJobHistoryList = new ArrayList<>();
        Set<Long> forceAttendanceRebuildIds = new LinkedHashSet<>();
        Set<Long> changedStatusEmployeeIds = new LinkedHashSet<>();
        // ====== 更新数据列表（覆盖导入） ======
        List<HrEmployeeFileBase> updateBaseList = new ArrayList<>();
        List<HrEmployeeFileJob> updateJobList = new ArrayList<>();
        List<HrEmployeeJobHistory> updateJobHistoryList = new ArrayList<>();
        List<HrEmployeeFileDeptPost> updateDeptPostList = new ArrayList<>();
        List<HrEmployeeFileCredential> updateCredentialList = new ArrayList<>();
        List<HrEmployeeFileBank> updateBankList = new ArrayList<>();
        List<HrEmployeeFileEmergency> updateEmergencyList = new ArrayList<>();
        List<HrEmployeeFileEducation> updateEducationList = new ArrayList<>();
        List<HrEmployeeFileWorkExp> updateWorkExpList = new ArrayList<>();
        List<HrEmployeeFileContract> updateContractList = new ArrayList<>();
        List<Long> updateEmployeeIdList = dataList.stream()
                .map(HrEmployeeImportDataVo::getExistingEmployeeId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, Set<Long>> deptMap = new HashMap<>();
        Map<Long, Long> jobMap = new HashMap<>();
        Map<Long, HrEmployeeFileJob> existingJobMap = new HashMap<>();
        Map<Long, Long> latestJobHistoryMap = new HashMap<>();
        Map<Long, Long> employeeCredentialMap = new HashMap<>();
        Map<Long, Long> employeeBankMap = new HashMap<>();
        Map<Long, Long> employeeEmergencyMap = new HashMap<>();
        if (CollUtil.isNotEmpty(updateEmployeeIdList)) {
            // 查询需要更新员工的部门
            List<HrEmployeeFileDeptPost> deptPosts = employeeFileDeptPostService.selectDeptPost(updateEmployeeIdList);
            deptMap = deptPosts.stream().collect(Collectors.groupingBy(HrEmployeeFileDeptPost::getEmployeeId, Collectors.mapping(HrEmployeeFileDeptPost::getDeptId, Collectors.toSet())));
            // 查询需要更新员工的history
            List<HrEmployeeFileJob> jobs = employeeFileJobService.selectByEmployeeIds(updateEmployeeIdList);
            existingJobMap = jobs.stream().collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId,
                    Function.identity(), (left, right) -> left));
            jobMap = jobs.stream().collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId, HrEmployeeFileJob::getId, (v1, v2) -> v1));
            List<HrEmployeeJobHistory> latestJobHistorys = jobHistoryService.getLatestHistoryByEmployeeIds(updateEmployeeIdList);
            latestJobHistoryMap = latestJobHistorys.stream().collect(Collectors.toMap(HrEmployeeJobHistory::getEmployeeId, HrEmployeeJobHistory::getId, (v1, v2) -> v1));
            // 查询需要更新员工的证件信息
            List<HrEmployeeFileCredential> hrEmployeeFileCredentials = credentialService.selectByEmployeeIds(updateEmployeeIdList);
            employeeCredentialMap = hrEmployeeFileCredentials.stream().collect(Collectors.toMap(HrEmployeeFileCredential::getEmployeeId, HrEmployeeFileCredential::getId, (v1, v2) -> v1));
            // 查询需要更新员工的银行信息
            List<HrEmployeeFileBank> hrEmployeeFileBanks = bankService.selectByEmployeeIds(updateEmployeeIdList);
            employeeBankMap = hrEmployeeFileBanks.stream().collect(Collectors.toMap(HrEmployeeFileBank::getEmployeeId, HrEmployeeFileBank::getId, (v1, v2) -> v1));
            // 查询需要更新员工的紧急联系信息
            List<HrEmployeeFileEmergency> emergencies = emergencyService.selectByEmployeeIds(updateEmployeeIdList);
            employeeEmergencyMap = emergencies.stream().collect(Collectors.toMap(HrEmployeeFileEmergency::getEmployeeId, HrEmployeeFileEmergency::getId, (v1, v2) -> v1));
        }
        for (HrEmployeeImportDataVo importDataVo : dataList) {
            Long existingId = importDataVo.getExistingEmployeeId();
            if (existingId != null) {
                updateEmployeeIdList.add(existingId);
                HrEmployeeFileJob existingJob = existingJobMap.get(existingId);
                if (existingJob == null || !Objects.equals(existingJob.getEmployeeStatus(), importDataVo.getEmployeeStatus())) {
                    changedStatusEmployeeIds.add(existingId);
                }
                if (existingJob == null
                        || !Objects.equals(existingJob.getEmployeeStatus(), importDataVo.getEmployeeStatus())
                        || (importDataVo.getEntryDate() != null
                        && !Objects.equals(HrAttBusinessDate.of(existingJob.getEntryDate()),
                        HrAttBusinessDate.of(importDataVo.getEntryDate())))) {
                    forceAttendanceRebuildIds.add(existingId);
                }
                buildBaseInfo(user, importDataVo, existingId, updateBaseList);
                HrEmployeeFileJob employeeFileJob = buildJob(user, importDataVo, existingId, insertJobList, updateJobList, jobMap, true);
                buildUpdateJobHistory(existingId, employeeFileJob, updateJobHistoryList, deleteJobHistoryList, latestJobHistoryMap);
                buildDeptPost(user, importDataVo, existingId, updateDeptPostList, deptMap, true);
                buildCredential(user, importDataVo, existingId, insertCredentialList, updateCredentialList, employeeCredentialMap, true);
                buildBank(user, importDataVo, existingId, insertBankList, updateBankList, employeeBankMap, true);
                buildEmergency(user, importDataVo, existingId, insertEmergencyList, updateEmergencyList, employeeEmergencyMap, true);
                if (!Boolean.TRUE.equals(importDataVo.getSkipEducation())) {
                    buildEducation(user, importDataVo, existingId, updateEducationList);
                }
                if (!Boolean.TRUE.equals(importDataVo.getSkipWorkExp())) {
                    buildWorkExp(user, importDataVo, existingId, updateWorkExpList);
                }
                if (!Boolean.TRUE.equals(importDataVo.getSkipContract())) {
                    buildContract(user, importDataVo, existingId, updateContractList);
                }
            } else {
                Long employeeId = IdWorker.getId();
                buildBaseInfo(user, importDataVo, employeeId, insertBaseList);
                HrEmployeeFileJob employeeFileJob = buildJob(user, importDataVo, employeeId, insertJobList, updateJobList, Collections.emptyMap(), false);
                buildInsertJobHistory(employeeFileJob, insertJobHistoryList);
                buildDeptPost(user, importDataVo, employeeId, insertDeptPostList, Collections.emptyMap(), false);
                buildCredential(user, importDataVo, employeeId, insertCredentialList, updateCredentialList, Collections.emptyMap(), false);
                buildBank(user, importDataVo, employeeId, insertBankList, updateBankList, Collections.emptyMap(), false);
                buildEmergency(user, importDataVo, employeeId, insertEmergencyList, updateEmergencyList, Collections.emptyMap(), false);
                if (!Boolean.TRUE.equals(importDataVo.getSkipEducation())) {
                    buildEducation(user, importDataVo, employeeId, insertEducationList);
                }
                if (!Boolean.TRUE.equals(importDataVo.getSkipWorkExp())) {
                    buildWorkExp(user, importDataVo, employeeId, insertWorkExpList);
                }
                if (!Boolean.TRUE.equals(importDataVo.getSkipContract())) {
                    buildContract(user, importDataVo, employeeId, insertContractList);
                }
            }

            process = process + div;
            importProcess.setProcessWithResult(process < 70 ? BigDecimal.valueOf(process).intValue() : 70, irList);
            importProgressService.setProgress(importProcess);
        }
        importProcess.setProcessWithResult(75, irList);
        importProgressService.setProgress(importProcess);

        // 编码规则处理（仅新增数据需要）
        fillEmployeeCode(irList, user, insertBaseList);

        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYSIS_FINISHED_VALID_PENDING_SAVE), dataList.size()));

        HrEmployeeImportUpdateDataVo insertDataVo = new HrEmployeeImportUpdateDataVo();
        insertDataVo.setBaseList(insertBaseList);
        insertDataVo.setJobList(insertJobList);
        insertDataVo.setJobHistoryList(insertJobHistoryList);
        insertDataVo.setDeptPostList(insertDeptPostList);
        insertDataVo.setCredentialList(insertCredentialList);
        insertDataVo.setBankList(insertBankList);
        insertDataVo.setEmergencyList(insertEmergencyList);
        insertDataVo.setEducationList(insertEducationList);
        insertDataVo.setWorkExpList(insertWorkExpList);
        insertDataVo.setContractList(insertContractList);
        doInsertEmployees(insertDataVo);
        importProcess.setProcessWithResult(85, irList);
        importProgressService.setProgress(importProcess);

        // ============ 数据持久化 - 更新（覆盖导入） ============
        HrEmployeeImportUpdateDataVo updateDataVo = new HrEmployeeImportUpdateDataVo();
        updateDataVo.setBaseList(updateBaseList);
        updateDataVo.setJobList(updateJobList);
        updateDataVo.setJobHistoryList(updateJobHistoryList);
        updateDataVo.setDeptPostList(updateDeptPostList);
        updateDataVo.setCredentialList(updateCredentialList);
        updateDataVo.setBankList(updateBankList);
        updateDataVo.setEmergencyList(updateEmergencyList);
        updateDataVo.setEducationList(updateEducationList);
        updateDataVo.setWorkExpList(updateWorkExpList);
        updateDataVo.setContractList(updateContractList);
        doUpdateForExistingEmployees(updateDataVo);
        importProcess.setProcessWithResult(90, irList);
        importProgressService.setProgress(importProcess);
        // 删除
        doDeleteForExistingEmployees(deleteJobHistoryList);
        // 状态批量写入后统一发布事件，不逐行失效设备，也不依赖后续考勤归属协调结果。
        insertJobList.stream().filter(job -> HrEmploymentStatusEnum.RESIGNED.getVal().equals(job.getEmployeeStatus()))
                .map(HrEmployeeFileJob::getEmployeeId).forEach(changedStatusEmployeeIds::add);
        employeeFileJobService.publishStatusChanges(changedStatusEmployeeIds);
        // 本批所有人事数据写完后统一协调一次，避免逐行复制组版本和登记消息。
        Set<Long> attendanceEmployeeIds = new LinkedHashSet<>(updateEmployeeIdList);
        insertBaseList.stream().map(HrEmployeeFileBase::getId).forEach(attendanceEmployeeIds::add);
        attendancePersonnel.refresh(user.getTenantId(), user.getOrgId(), attendanceEmployeeIds, forceAttendanceRebuildIds);
        importProcess.setProcessWithResult(95, irList);
        importProgressService.setProgress(importProcess);
    }

    private void doDeleteForExistingEmployees(List<Long> deleteJobHistoryList) {
        if (CollUtil.isNotEmpty(deleteJobHistoryList)) {
            jobHistoryService.remove(new LambdaUpdateWrapper<HrEmployeeJobHistory>().in(HrEmployeeJobHistory::getEmployeeId, deleteJobHistoryList));
        }
    }

    private void fillEmployeeCode(List<ImportValidatorResult> irList, SecurityUserInfo user, List<HrEmployeeFileBase> baseList) {
        if (CollUtil.isNotEmpty(baseList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> employeeIds = new HashSet<>();
            for (HrEmployeeFileBase fileBase : baseList) {
                Long employeeId = fileBase.getId();
                employeeIds.add(employeeId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(employeeId);
                billIdAndBillCodes.add(bill);
            }
            BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_FILE, BizSourceBillTypeEnum.EMPLOYEE_FILE,
                    user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
            try {
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                for (HrEmployeeFileBase fileBase : baseList) {
                    fileBase.setEmployeeCode(billCodeMap.get(fileBase.getId()));
                }
            } catch (Exception e) {
                ImportValidatorResult validatorResult = ImportValidatorResult.error(ExceptionUtil.getRootCause(e).getMessage());
                validatorResult.setRowNumber(4);
                irList.add(validatorResult);
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_IMPORT_FAILED);
            }
        }
    }

    private static void buildContract(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileContract> contractList) {
        if (CharSequenceUtil.isNotBlank(importDataVo.getContractCompany())
                && ObjectUtil.isNotNull(importDataVo.getContractStartDate())
                && ObjectUtil.isNotNull(importDataVo.getContractEndDate())) {
            HrEmployeeFileContract contract = new HrEmployeeFileContract();
            contract.setEmployeeId(employeeId);
            contract.setId(importDataVo.getContractDuplicateId());
            contract.setSignCompany(importDataVo.getContractCompany());
            contract.setContractType(importDataVo.getContractType());
            contract.setStartDate(importDataVo.getContractStartDate());
            contract.setEndDate(importDataVo.getContractEndDate());
            contract.setOrgId(user.getOrgId());
            contractList.add(contract);
        }
    }

    private static void buildWorkExp(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileWorkExp> workExpList) {
        if (CharSequenceUtil.isNotBlank(importDataVo.getBeforeCompanyName())
                && ObjectUtil.isNotNull(importDataVo.getBeforeWorkStartDate())
                && ObjectUtil.isNotNull(importDataVo.getBeforeWorkEndDate())) {
            HrEmployeeFileWorkExp workExp = new HrEmployeeFileWorkExp();
            workExp.setEmployeeId(employeeId);
            workExp.setId(importDataVo.getWorkExpDuplicateId());
            workExp.setCompanyName(importDataVo.getBeforeCompanyName());
            workExp.setPostName(importDataVo.getBeforePostName());
            workExp.setLeaveReason(importDataVo.getLeaveReason());
            workExp.setStartDate(importDataVo.getBeforeWorkStartDate());
            workExp.setEndDate(importDataVo.getBeforeWorkEndDate());
            workExp.setOrgId(user.getOrgId());
            workExpList.add(workExp);
        }
    }

    private static void buildEducation(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileEducation> educationList) {
        if (CharSequenceUtil.isNotBlank(importDataVo.getSchoolName())
                && ObjectUtil.isNotNull(importDataVo.getEducationStartDate())
                && ObjectUtil.isNotNull(importDataVo.getEducationEndDate())) {
            HrEmployeeFileEducation education = new HrEmployeeFileEducation();
            education.setEmployeeId(employeeId);
            education.setId(importDataVo.getEducationDuplicateId());
            education.setEducationLevel(importDataVo.getEducationLevel());
            education.setMajor(importDataVo.getMajor());
            education.setSchoolName(importDataVo.getSchoolName());
            education.setStartDate(importDataVo.getEducationStartDate());
            education.setEndDate(importDataVo.getEducationEndDate());
            education.setStudyType(importDataVo.getEducationType());
            education.setOrgId(user.getOrgId());
            educationList.add(education);
        }
    }

    private static void buildEmergency(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileEmergency> insertEmergencyList,
                                       List<HrEmployeeFileEmergency> updateEmergencyList, Map<Long, Long> employeeBankMap, boolean update) {
        HrEmployeeFileEmergency emergency = new HrEmployeeFileEmergency();
        emergency.setEmployeeId(employeeId);
        emergency.setContactName(importDataVo.getEmergencyContactName());
        emergency.setContactRelation(importDataVo.getEmergencyContactRelation());
        emergency.setContactPhone(importDataVo.getEmergencyContactPhone());
        emergency.setOrgId(user.getOrgId());
        if (update) {
            if (employeeBankMap.containsKey(employeeId)) {
                updateEmergencyList.add(emergency);
            } else {
                insertEmergencyList.add(emergency);
            }
        } else {
            insertEmergencyList.add(emergency);
        }
    }

    private static void buildBank(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileBank> insertBankList,
                                  List<HrEmployeeFileBank> updateBankList, Map<Long, Long> employeeBankMap, boolean update) {
        HrEmployeeFileBank bank = new HrEmployeeFileBank();
        bank.setEmployeeId(employeeId);
        bank.setAccountName(importDataVo.getAccountName());
        bank.setBankCardNo(importDataVo.getBankCardNo());
        bank.setBankId(importDataVo.getBankId());
        bank.setBankName(importDataVo.getBankName());
        bank.setBankBranch(importDataVo.getBankBranch());
        bank.setOrgId(user.getOrgId());
        if (update) {
            if (employeeBankMap.containsKey(employeeId)) {
                updateBankList.add(bank);
            } else {
                insertBankList.add(bank);
            }
        } else {
            insertBankList.add(bank);
        }
    }

    private static void buildCredential(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId,
                                        List<HrEmployeeFileCredential> insertCredentialList, List<HrEmployeeFileCredential> updateCredentialList,
                                        Map<Long, Long> employeeCredentialMap, boolean update) {
        HrEmployeeFileCredential credential = new HrEmployeeFileCredential();
        credential.setEmployeeId(employeeId);
        credential.setIdType(importDataVo.getIdType());
        credential.setIdNo(importDataVo.getIdCardNo());
        credential.setIdStartDate(importDataVo.getIdStartDate());
        credential.setIdEndDate(importDataVo.getIdEndDate());
        credential.setSocialSecurityAccount(importDataVo.getSocialSecurityAccount());
        credential.setFundAccount(importDataVo.getFundAccount());
        credential.setOrgId(user.getOrgId());
        if (update) {
            if (employeeCredentialMap.containsKey(employeeId)) {
                credential.setId(employeeCredentialMap.get(employeeId));
                updateCredentialList.add(credential);
            } else {
                insertCredentialList.add(credential);
            }
        } else {
            insertCredentialList.add(credential);
        }
    }

    private static void buildDeptPost(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, Long employeeId, List<HrEmployeeFileDeptPost> deptPostList,
                                      Map<Long, Set<Long>> deptMap, boolean update) {
        if (ObjectUtil.isNotNull(importDataVo.getDeptId()) || ObjectUtil.isNotNull(importDataVo.getPostId())
                || ObjectUtil.isNotNull(importDataVo.getDirectManagerId()) || ObjectUtil.isNotNull(importDataVo.getSubManagerId())) {
            if (update && deptMap.containsKey(employeeId)) {
                Set<Long> dbDeptIds = deptMap.get(employeeId);
                if (ObjectUtil.isNotNull(importDataVo.getDeptId()) && dbDeptIds.contains(importDataVo.getDeptId())) {
                    return;
                }
            }
            HrEmployeeFileDeptPost deptPost = new HrEmployeeFileDeptPost();
            deptPost.setEmployeeId(employeeId);
            deptPost.setDeptId(importDataVo.getDeptId());
            deptPost.setPostId(importDataVo.getPostId());
            log.debug("员工导入部门岗位待落库: row={}, userName={}, employeeId={}, deptId={}, postId={}",
                    importDataVo.getRowIndex(), importDataVo.getUserName(), employeeId,
                    importDataVo.getDeptId(), importDataVo.getPostId());
            deptPost.setDirectManagerId(importDataVo.getDirectManagerId());
            deptPost.setSubManagerId(importDataVo.getSubManagerId());
            deptPost.setOrgId(user.getOrgId());
            deptPost.setIsMain(Boolean.TRUE);
            deptPostList.add(deptPost);
        }
    }

    private static HrEmployeeFileJob buildJob(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, long employeeId,
                                              List<HrEmployeeFileJob> insertJobList, List<HrEmployeeFileJob> updateJobList,
                                              Map<Long, Long> jobMap, boolean update) {
        HrEmployeeFileJob job = new HrEmployeeFileJob();
        job.setEmployeeId(employeeId);
        job.setEmployeeType(importDataVo.getEmployeeType());
        job.setEmployeeStatus(importDataVo.getEmployeeStatus());
        job.setEntryDate(importDataVo.getEntryDate());
        job.setRegularDate(importDataVo.getRegularDate());
        job.setWorkPhone(importDataVo.getWorkPhone());
        job.setWorkEmail(importDataVo.getWorkEmail());
        job.setWorkAddress(importDataVo.getWorkAddress());
        job.setOrgId(user.getOrgId());
        if (update) {
            if (jobMap.containsKey(employeeId)) {
                updateJobList.add(job);
            } else {
                insertJobList.add(job);
            }
        } else {
            insertJobList.add(job);
        }
        return job;
    }

    private static void buildUpdateJobHistory(Long employeeId, HrEmployeeFileJob job, List<HrEmployeeJobHistory> jobHistoryList,
                                              List<Long> deleteJobHistoryList, Map<Long, Long> latestJobHistoryMap) {
        if (Objects.isNull(job)) {
            deleteJobHistoryList.add(employeeId);
        } else {
            if (ObjectUtil.isNull(job.getEntryDate())) {
                return;
            }
            HrEmployeeJobHistory jobHistory = new HrEmployeeJobHistory();
            if (latestJobHistoryMap.containsKey(job.getEmployeeId())) {
                jobHistory.setId(latestJobHistoryMap.get(job.getEmployeeId()));
            } else {
                jobHistory.setId(IdWorker.getId());
            }
            jobHistory.setEmployeeId(job.getEmployeeId());
            jobHistory.setEntryDate(job.getEntryDate());
            jobHistory.setLeaveDate(null);
            if (Objects.nonNull(job.getEmployeeStatus())) {
                if (HrEmploymentStatusEnum.RESIGNED.getVal().equals(job.getEmployeeStatus())) {
                    jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.RESIGNED.getVal());
                } else if (HrEmploymentStatusEnum.RETIRED.getVal().equals(job.getEmployeeStatus())) {
                    jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.RETIRED.getVal());
                } else {
                    jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
                }
            } else {
                jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
            }
            jobHistory.setOrgId(job.getOrgId());
            jobHistoryList.add(jobHistory);
        }
    }

    private static void buildInsertJobHistory(HrEmployeeFileJob job, List<HrEmployeeJobHistory> jobHistoryList) {
        if (Objects.nonNull(job) && Objects.nonNull(job.getEmployeeStatus()) && Objects.nonNull(job.getEntryDate())) {
            HrEmployeeJobHistory jobHistory = new HrEmployeeJobHistory();
            jobHistory.setEmployeeId(job.getEmployeeId());
            jobHistory.setEntryDate(job.getEntryDate());
            jobHistory.setLeaveDate(null);
            jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
            jobHistory.setOrgId(job.getOrgId());
            jobHistoryList.add(jobHistory);
        }
    }

    private static void buildBaseInfo(SecurityUserInfo user, HrEmployeeImportDataVo importDataVo, long employeeId, List<HrEmployeeFileBase> baseList) {
        HrEmployeeFileBase base = new HrEmployeeFileBase();
        base.setId(employeeId);
        base.setEmployeeName(importDataVo.getUserName());
        base.setEnglishName(importDataVo.getEnName());
        base.setPhone(importDataVo.getPhone());
        base.setPersonalEmail(importDataVo.getEmail());
        base.setWechat(importDataVo.getWechatNo());
        base.setEmployeeJobNumber(importDataVo.getEmployeeNo());
        base.setGender(importDataVo.getGender());
        base.setCalendarType(1);
        base.setBirthDate(importDataVo.getBirthDate());
        base.setNation(importDataVo.getNation());
        base.setHouseholdAddress(importDataVo.getHouseholdAddress());
        base.setResidentialAddress(importDataVo.getResidentialAddress());
        base.setPoliticalStatus(importDataVo.getPoliticalStatus());
        base.setMaritalStatus(importDataVo.getMaritalStatus());
        base.setFirstWorkDate(importDataVo.getFirstWorkDate());
        base.setForeignLanguage(importDataVo.getForeignLanguage());
        base.setForeignLanguageLevel(importDataVo.getForeignLanguageLevel());
        base.setOrgId(user.getOrgId());
        baseList.add(base);
    }

    /**
     * 新增导入 - 批量新增员工
     */
    private void doInsertEmployees(HrEmployeeImportUpdateDataVo insertDataVo) {
        // ============ 数据持久化 - 新增 ============
        if (CollUtil.isNotEmpty(insertDataVo.getBaseList())) {
            saveBatch(insertDataVo.getBaseList(), 200);
        }
        if (CollUtil.isNotEmpty(insertDataVo.getJobList())) {
            employeeFileJobService.saveBatch(insertDataVo.getJobList(), 200);
        }

        if (CollUtil.isNotEmpty(insertDataVo.getJobHistoryList())) {
            jobHistoryService.saveBatch(insertDataVo.getJobHistoryList(), 200);
        }

        if (CollUtil.isNotEmpty(insertDataVo.getDeptPostList())) {
            List<HrEmployeeFileDeptPost> insertDeptPostList = insertDataVo.getDeptPostList();
            long insertPostNullCount = insertDeptPostList.stream().filter(item -> item.getPostId() == null).count();
            log.info("员工导入部门岗位落库(新增): deptPostRows={}, postIdNullRows={}",
                    insertDeptPostList.size(), insertPostNullCount);
            employeeFileDeptPostService.saveBatch(insertDeptPostList, 200);
        }

        if (CollUtil.isNotEmpty(insertDataVo.getCredentialList())) {
            credentialService.saveBatch(insertDataVo.getCredentialList(), 200);
        }
        if (CollUtil.isNotEmpty(insertDataVo.getBankList())) {
            bankService.saveBatch(insertDataVo.getBankList(), 200);
        }

        if (CollUtil.isNotEmpty(insertDataVo.getEmergencyList())) {
            emergencyService.saveBatch(insertDataVo.getEmergencyList(), 200);
        }
        if (CollUtil.isNotEmpty(insertDataVo.getEducationList())) {
            educationService.saveBatch(insertDataVo.getEducationList(), 200);
        }
        if (CollUtil.isNotEmpty(insertDataVo.getWorkExpList())) {
            workExpService.saveBatch(insertDataVo.getWorkExpList(), 200);
        }
        if (CollUtil.isNotEmpty(insertDataVo.getContractList())) {
            contractService.saveBatch(insertDataVo.getContractList(), 200);
        }
    }

    /**
     * 覆盖导入 - 批量更新已有员工
     */
    private void doUpdateForExistingEmployees(HrEmployeeImportUpdateDataVo updateDataVo) {
        // 更新基础信息表
        if (CollUtil.isNotEmpty(updateDataVo.getBaseList())) {
            baseMapper.updateForImport(updateDataVo.getBaseList());
        }

        // 更新工作信息表
        if (CollUtil.isNotEmpty(updateDataVo.getJobList())) {
            employeeFileJobService.updateJobForImport(updateDataVo.getJobList());
        }

        if (CollUtil.isNotEmpty(updateDataVo.getJobHistoryList())) {
            jobHistoryService.updateJobHistoryForImport(updateDataVo.getJobHistoryList());
        }

        // 新增主部门记录
        if (CollUtil.isNotEmpty(updateDataVo.getDeptPostList())) {
            List<HrEmployeeFileDeptPost> updateDeptPostList = updateDataVo.getDeptPostList();
            long updatePostNullCount = updateDeptPostList.stream().filter(item -> item.getPostId() == null).count();
            log.info("员工导入部门岗位落库(覆盖更新): deptPostRows={}, distinctEmployees={}, postIdNullRows={}",
                    updateDeptPostList.size(),
                    updateDeptPostList.stream().map(HrEmployeeFileDeptPost::getEmployeeId).distinct().count(),
                    updatePostNullCount);
            List<Long> employeeIds = updateDeptPostList.stream().map(HrEmployeeFileDeptPost::getEmployeeId).distinct().collect(Collectors.toList());
            employeeFileDeptPostService.updateBatchMain(employeeIds);
            employeeFileDeptPostService.saveBatch(updateDeptPostList, 200);
        }

        // 更新证件信息表
        if (CollUtil.isNotEmpty(updateDataVo.getCredentialList())) {
            credentialService.updateCredentialForImport(updateDataVo.getCredentialList());
        }

        // 更新银行信息表
        if (CollUtil.isNotEmpty(updateDataVo.getBankList())) {
            bankService.updateBankForImport(updateDataVo.getBankList());
        }

        // 更新紧急联系人表
        if (CollUtil.isNotEmpty(updateDataVo.getEmergencyList())) {
            emergencyService.updateEmergencyForImport(updateDataVo.getEmergencyList());
        }

        // 更新教育信息表
        if (CollUtil.isNotEmpty(updateDataVo.getEducationList())) {
            educationService.saveOrUpdateBatch(updateDataVo.getEducationList(), 200);
        }

        // 更新工作经历表
        if (CollUtil.isNotEmpty(updateDataVo.getWorkExpList())) {
            workExpService.saveOrUpdateBatch(updateDataVo.getWorkExpList(), 200);
        }

        // 更新合同信息表
        if (CollUtil.isNotEmpty(updateDataVo.getContractList())) {
            contractService.saveOrUpdateBatch(updateDataVo.getContractList(), 200);
        }
    }

    /** 部门解析失败原因：名称在系统中重名 */
    private static final String DEPT_DUPLICATE_REASON = "DEPT_DUPLICATE";
    /** 部门解析失败原因：系统中不存在该部门 */
    private static final String DEPT_NOT_EXIST_REASON = "DEPT_NOT_EXIST";
    /** 岗位解析失败原因：名称在系统中重名 */
    private static final String POST_DUPLICATE_REASON = "POST_DUPLICATE";
    /** 岗位解析失败原因：岗位存在但不属于所选部门（含该部门未配置任何岗位） */
    private static final String POST_NOT_IN_DEPT_REASON = "POST_NOT_IN_DEPT";
    /** 岗位解析失败原因：系统中不存在该岗位 */
    private static final String POST_NOT_EXIST_REASON = "POST_NOT_EXIST";

    private void verifyDataList(List<HrEmployeeImportDataVo> dataList,
                                List<ImportValidatorResult> irList,
                                ImportProcess importProcess,
                                SecurityUserInfo user,
                                Map<String, String> importMessageMap,
                                Integer duplicateHandlingMode) {
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        // 1. 构建上下文
        EmployeeImportContext context = buildImportContext(user);

        // 部门/岗位解析可观测性结果（只服务于日志，不参与业务判断与落库）
        HrEmployeeDeptPostResolveResult resolveResult = new HrEmployeeDeptPostResolveResult();
        resolveResult.initOrg(user.getOrgId());

        // ===================== 导入数据内部重复判断集合 =====================
        Set<String> excelNamePhoneSet = new HashSet<>();
        Set<String> excelPhoneSet = new HashSet<>();

        // ===================== 【核心：只循环 1 次】 =====================
        for (int i = 0; i < dataList.size(); i++) {
            HrEmployeeImportDataVo importDataVo = dataList.get(i);

            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(importDataVo.getRowIndex());
            // 返回的错误信息集合
            List<ImportResult> results = new LinkedList<>();

            // 字段长度校验 及必填项校验
            List<ImportResult> validate = ValidatorUtil.validate(importDataVo);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }

            if (CharSequenceUtil.isNotBlank(importDataVo.getForeignLanguage())) {
                Set<String> languages = Set.of("英语", "日语", "韩语", "俄语", "法语", "德语", "西班牙语", "葡萄牙语", "阿拉伯语", "其他");
                boolean supported = Arrays.stream(importDataVo.getForeignLanguage().split("[,，]"))
                        .map(String::trim).allMatch(languages::contains);
                if (!supported) {
                    results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_FOREIGN_LANGUAGE_UN_SUPPORT), importDataVo.getForeignLanguage()));
                }
            }

            // -------------------- 2. 姓名+联系电话 重复判断 --------------------
            String phone = importDataVo.getPhone();
            String userName = importDataVo.getUserName();
            if (CharSequenceUtil.isNotBlank(phone)) {
                String namePhoneKey = CharSequenceUtil.join("_", userName, phone);
                // Excel内部相同电话不同姓名校验
                if (excelPhoneSet.contains(phone) && !excelNamePhoneSet.contains(namePhoneKey)) {
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.EMPLOYEE_PHONE_ALREADY_EXIST), phone));
                    importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
                } else if (context.getDbNamePhoneMap().containsKey(namePhoneKey)) {
                    // 姓名+电话 在数据库中匹配到已有员工
                    Long existEmpId = context.getDbNamePhoneMap().get(namePhoneKey);
                    if (NumberConstants.INTEGER_ONE.equals(duplicateHandlingMode)) {
                        // 覆盖模式（默认）
                        importDataVo.setExistingEmployeeId(existEmpId);
                    } else {
                        // 跳过模式
                        importDataVo.setSkip(true);
                        resolveResult.addSkippedRow();
                        log.info("员工导入行被跳过(重复-跳过模式): row={}, userName={}, phone={}, existingEmployeeId={}",
                                importDataVo.getRowIndex(), userName, phone, existEmpId);
                    }
                } else if (context.getDbPhoneSet().contains(phone) && !context.getDbNamePhoneMap().containsKey(namePhoneKey)) {
                    // 电话匹配但姓名不同 -> 报错
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.EMPLOYEE_PHONE_ALREADY_EXIST), phone));
                    importValidatorResult.setState(ImportResultTypeEnum.ERROR.getValue());
                }
                excelPhoneSet.add(phone);
                excelNamePhoneSet.add(namePhoneKey);
            }

            // 数据填充
            resolveResult.addTotalRow();
            fillEmployeeImportData(importMessageMap, importDataVo, results, context, resolveResult);

            importDuplicateValidateService.validate(importDataVo, duplicateHandlingMode);

            // 校验模块是否完整
            validateEmployeeModuleInfo(importMessageMap, importDataVo, results);

            importValidatorResult.setResults(results);
            irList.add(importValidatorResult);
        }
        // 部门/岗位解析汇总日志：定位「部门/岗位为什么没有导入」的核心入口
        log.info("员工导入部门岗位解析汇总: orgId={}, {}, skippedRows={}, removedRows={}",
                user.getOrgId(), resolveResult.summary(), resolveResult.getSkippedRows(),
                dataList.stream().filter(vo -> Boolean.TRUE.equals(vo.getSkip())).count());
        if (resolveResult.hasAnyFail()) {
            log.warn("员工导入部门岗位解析失败明细(最多{}条): {}",
                    HrEmployeeDeptPostResolveResult.DETAIL_LOG_LIMIT, resolveResult.getFailDetails());
        }

        // 移除跳过的行
        dataList.removeIf(vo -> Boolean.TRUE.equals(vo.getSkip()));

        importProcess.setProcessWithResult(10, irList);
        importProgressService.setProgress(importProcess);
    }

    private EmployeeImportContext buildImportContext(SecurityUserInfo user) {
        EmployeeImportContext context = new EmployeeImportContext();
        // 性别
        Map<String, String> sexNameMap = MapUtil.inverse(DictUtils.selectDictByType(DictDataEnum.SYS_USER_SEX.getDictType()));

        // 银行信息
        Map<Object, String> bankNameMap = MapUtil.inverse(sysBaseDataService.baseDataMap(BaseDataTypeConstants.BANK));

        // 合同类型
        Map<String, Long> contractTypeMap = auxiliaryService.getContractTypeMap();

        // 员工列表
        List<HrEmployeeFileBase> orgEmployees = baseMapper.selectList(new LambdaQueryWrapper<>(HrEmployeeFileBase.class).eq(HrEmployeeFileBase::getOrgId, user.getOrgId()));
        Map<String, Long> employeeNameMap = orgEmployees.stream().collect(Collectors.toMap(HrEmployeeFileBase::getEmployeeName, HrEmployeeFileBase::getId, (v1, v2) -> v1));

        // 部门信息
        List<SysDeptListVo> orgDeptListVo = deptService.getOrgDeptListVo();
        // 最终结果：不重复的部门名 -> 部门ID
        Map<String, Long> deptNameMap = new HashMap<>();
        // 重复数据单独存放
        List<String> duplicateDeptNames = new ArrayList<>();
        if (orgDeptListVo != null && !orgDeptListVo.isEmpty()) {
            orgDeptListVo.forEach(vo -> {
                String deptName = vo.getDeptName() == null ? "" : vo.getDeptName().trim();
                Long deptId = vo.getDeptId();
                if (deptNameMap.containsKey(deptName)) {
                    duplicateDeptNames.add(deptName);
                } else {
                    deptNameMap.put(deptName, deptId);
                }
            });
        }

        // 岗位信息
        List<SysPost> orgPostListVo = postService.getOrgPostList();
        // 不重复的岗位名 → 岗位ID
        Map<String, Long> postNameMap = new HashMap<>();
        // 重复的岗位数据单独存放
        List<String> duplicatePostName = new ArrayList<>();

        // 安全遍历（null / 空集合都不报错）
        if (orgPostListVo != null && !orgPostListVo.isEmpty()) {
            orgPostListVo.forEach(post -> {
                String postName = post.getPostName() == null ? "" : post.getPostName().trim();
                if (postNameMap.containsKey(postName)) {
                    // 重复了 → 加入重复列表
                    duplicatePostName.add(postName);
                } else {
                    // 不重复 → 放入正常map
                    postNameMap.put(postName, post.getPostId());
                }
            });
        }

        // 获取部门与岗位关联关系
        List<SysPostDept> postDepts = postService.getPostDeptByOrgId(user.getOrgId());
        Map<Long, List<Long>> deptPostMap = Optional.ofNullable(postDepts)
                .orElseGet(Collections::emptyList)
                .stream()
                .collect(Collectors.groupingBy(
                        SysPostDept::getDeptId,
                        Collectors.mapping(SysPostDept::getPostId, Collectors.toList())
                ));
        // ===================== 一次性加载数据库数据（只查1次） =====================
        // 本组织员工基础信息（电话、邮箱）
        List<HrEmployeeFileBase> orgBases = baseMapper.selectList(
                new LambdaQueryWrapper<HrEmployeeFileBase>()
                        .eq(HrEmployeeFileBase::getOrgId, user.getOrgId())
        );
        Set<String> dbPhoneSet = orgBases.stream().map(HrEmployeeFileBase::getPhone).filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        // 姓名_手机号 -> 员工Base （用于姓名+电话判重）
        Map<String, Long> dbNamePhoneMap = new HashMap<>();
        for (HrEmployeeFileBase emp : orgBases) {
            if (CharSequenceUtil.isNotBlank(emp.getPhone())) {
                if (CharSequenceUtil.isNotBlank(emp.getEmployeeName())) {
                    String key = CharSequenceUtil.join("_", emp.getEmployeeName(), emp.getPhone());
                    dbNamePhoneMap.put(key, emp.getId());
                }
            }
        }
        // 岗位ID -> 岗位名称（仅保留名称唯一的岗位，供日志输出部门已配置的岗位）
        Map<Long, String> postIdToNameMap = new HashMap<>();
        postNameMap.forEach((postName, postId) -> postIdToNameMap.putIfAbsent(postId, postName));

        log.info("员工导入字典快照: orgId={}, deptCount={}, duplicateDeptCount={}, postCount={}, duplicatePostCount={}, deptPostRelCount={}, duplicateDepts={}, duplicatePosts={}",
                user.getOrgId(), deptNameMap.size(), duplicateDeptNames.size(),
                postNameMap.size(), duplicatePostName.size(), deptPostMap.values().stream().mapToInt(List::size).sum(),
                duplicateDeptNames, duplicatePostName);

        context.setDuplicateDeptNames(duplicateDeptNames);
        context.setDeptNameMap(deptNameMap);
        context.setDuplicatePostName(duplicatePostName);
        context.setPostNameMap(postNameMap);
        context.setDeptPostMap(deptPostMap);
        context.setPostIdToNameMap(postIdToNameMap);
        context.setEmployeeNameMap(employeeNameMap);
        context.setSexNameMap(sexNameMap);
        context.setBankNameMap(bankNameMap);
        context.setContractTypeMap(contractTypeMap);
        context.setDbPhoneSet(dbPhoneSet);
        context.setDbNamePhoneMap(dbNamePhoneMap);
        return context;
    }

    private static void fillEmployeeImportData(Map<String, String> importMessageMap,
                                               HrEmployeeImportDataVo importDataVo,
                                               List<ImportResult> results,
                                               EmployeeImportContext context,
                                               HrEmployeeDeptPostResolveResult resolveResult) {

        Map<String, Long> employeeNameMap = context.getEmployeeNameMap();
        Map<String, String> sexNameMap = context.getSexNameMap();
        Map<Object, String> bankNameMap = context.getBankNameMap();
        Map<String, Long> contractTypeMap = context.getContractTypeMap();
        fillJobInfo(importMessageMap, importDataVo, results);
        fillDeptPostInfo(importMessageMap, importDataVo, results, context, resolveResult);
        fillPersonalInfo(importMessageMap, importDataVo, results, sexNameMap);
        fillEducationInfo(importMessageMap, importDataVo, results);
        fillOtherInfo(importMessageMap, importDataVo, results, bankNameMap);
        fillWorkInfo(importMessageMap, importDataVo, results);
        fillContractInfo(importMessageMap, importDataVo, results, contractTypeMap);
    }

    private static void fillOtherInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results, Map<Object, String> bankNameMap) {
        // 证件类型
        if (CharSequenceUtil.isNotBlank(importDataVo.getIdCardTypeStr())) {
            HrEmployeeIdCardTypeEnum idCardTypeEnum = HrEmployeeIdCardTypeEnum.getByDesc(importDataVo.getIdCardTypeStr());
            if (idCardTypeEnum != null) {
                importDataVo.setIdType(idCardTypeEnum.getCode());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_ID_CARD_TYPE_UN_SUPPORT), importDataVo.getIdCardTypeStr()));
            }
        }
        // 证件有效期校验
        String idStartDateStr = importDataVo.getIdStartDateStr();
        String idEndDateStr = importDataVo.getIdEndDateStr();
        // 去空格判空
        boolean hasStart = StringUtils.hasText(idStartDateStr);
        boolean hasEnd = StringUtils.hasText(idEndDateStr);
        if (hasStart != hasEnd) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_ID_DATE_BOTH_REQUIRE)));
        } else if (hasStart && hasEnd) {
            // 证件有效期起始日期
            try {
                DateTime parse = DateUtil.parse(importDataVo.getIdStartDateStr());
                importDataVo.setIdStartDate(parse);
            } catch (Exception e) {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_ID_START_DATE_ERROR), importDataVo.getIdStartDateStr()));
            }
            // 证件有效期截止日期
            try {
                DateTime parse = DateUtil.parse(importDataVo.getIdEndDateStr());
                importDataVo.setIdEndDate(parse);
            } catch (Exception e) {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_ID_EMD_DATE_ERROR), importDataVo.getIdEndDateStr()));
            }
        }

        // 首次参加工作日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getFirstWorkDateStr());
            importDataVo.setFirstWorkDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_FIRST_WORK_DATE_ERROR), importDataVo.getFirstWorkDateStr()));
        }

        // 开户银行 （基础数据）
        if (CharSequenceUtil.isNotBlank(importDataVo.getBankName())) {
            String trimBankName = importDataVo.getBankName().trim();
            if (bankNameMap.containsKey(trimBankName)) {
                String bankId = bankNameMap.get(trimBankName);
                importDataVo.setBankId(Long.valueOf(bankId));
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_BANK_NAME_UN_SUPPORT), importDataVo.getBankName()));
            }
        }
    }

    private static void fillWorkInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results) {
        // 前工作开始日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getBeforeWorkStartDateStr());
            importDataVo.setBeforeWorkStartDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_BEFORE_WORK_START_DATE_ERROR), importDataVo.getBeforeWorkStartDateStr()));
        }
        // 前工作结束日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getBeforeWorkEndDateStr());
            importDataVo.setBeforeWorkEndDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_BEFORE_WORK_END_DATE_ERROR), importDataVo.getBeforeWorkEndDateStr()));
        }
    }

    private static void fillContractInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results, Map<String, Long> contractTypeMap) {
        // 最新合同类型 (辅助资料)
        if (CharSequenceUtil.isNotBlank(importDataVo.getContractTypeStr())) {
            Long contractTypeId = contractTypeMap.get(importDataVo.getContractTypeStr().trim());
            importDataVo.setContractType(contractTypeId);
        }

        // 最新合同开始日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getContractStartDateStr());
            importDataVo.setContractStartDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_CONTRACT_START_DATE_ERROR), importDataVo.getContractStartDateStr()));
        }

        // 最新合同结束日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getContractEndDateStr());
            importDataVo.setContractEndDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_CONTRACT_END_DATE_ERROR), importDataVo.getContractEndDateStr()));
        }
    }

    private static void fillEducationInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results) {
        // 最高学历层次
        if (CharSequenceUtil.isNotBlank(importDataVo.getEducationLevelStr())) {
            HrEmployeeEducationEnum educationEnum = HrEmployeeEducationEnum.getByDesc(importDataVo.getEducationLevelStr());
            if (educationEnum != null) {
                importDataVo.setEducationLevel(educationEnum.getVal());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_EDUCATION_LEVEL_UN_SUPPORT), importDataVo.getEducationLevelStr()));
            }
        }

        // 最高学历开始日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getEducationStartDateStr());
            importDataVo.setEducationStartDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_EDUCATION_START_DATE_ERROR), importDataVo.getEducationStartDateStr()));
        }
        // 最高学历结束日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getEducationEndDateStr());
            importDataVo.setEducationEndDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_EDUCATION_END_DATE_ERROR), importDataVo.getEducationEndDateStr()));
        }
        // 最高学历类型
        if (CharSequenceUtil.isNotBlank(importDataVo.getEducationTypeStr())) {
            HrEducationTypeEnum educationTypeEnum = HrEducationTypeEnum.getByDesc(importDataVo.getEducationTypeStr());
            if (educationTypeEnum != null) {
                importDataVo.setEducationType(educationTypeEnum.getCode());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_EDUCATION_TYPE_UN_SUPPORT), importDataVo.getEducationTypeStr()));
            }
        }
    }

    private static void fillPersonalInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results, Map<String, String> sexNameMap) {
        // 性别 (字典表)
        if (CharSequenceUtil.isNotBlank(importDataVo.getGenderStr())) {
            String gender = sexNameMap.get(importDataVo.getGenderStr());
            if (gender != null) {
                importDataVo.setGender(gender);
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_GENDER_UN_SUPPORT), importDataVo.getGenderStr()));
            }
        }

        // 出生日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getBirthDateStr());
            importDataVo.setBirthDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_BIRTH_DATE_ERROR), importDataVo.getBirthDateStr()));
        }
        // 政治面貌
        if (CharSequenceUtil.isNotBlank(importDataVo.getPoliticalStatusStr())) {
            HrEmployeePoliticalStatusEnum politicalStatusEnum = HrEmployeePoliticalStatusEnum.getByDesc(importDataVo.getPoliticalStatusStr());
            if (politicalStatusEnum != null) {
                importDataVo.setPoliticalStatus(politicalStatusEnum.getCode());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POLITICAL_STATUS_UN_SUPPORT), importDataVo.getPoliticalStatusStr()));
            }
        }

        // 婚姻状况
        if (CharSequenceUtil.isNotBlank(importDataVo.getMaritalStatusStr())) {
            HrMaritalStatusEnum maritalStatusEnum = HrMaritalStatusEnum.getByDesc(importDataVo.getMaritalStatusStr());
            if (maritalStatusEnum != null) {
                importDataVo.setMaritalStatus(maritalStatusEnum.getCode());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_MARITAL_STATUS_UN_SUPPORT), importDataVo.getMaritalStatusStr()));
            }
        }
    }

    private static void fillDeptPostInfo(Map<String, String> importMessageMap,
                                         HrEmployeeImportDataVo importDataVo,
                                         List<ImportResult> results,
                                         EmployeeImportContext context,
                                         HrEmployeeDeptPostResolveResult resolveResult) {
        List<String> duplicateDeptNames = context.getDuplicateDeptNames();
        Map<String, Long> deptNameMap = context.getDeptNameMap();
        List<String> duplicatePostName = context.getDuplicatePostName();
        Map<String, Long> postNameMap = context.getPostNameMap();
        Map<Long, List<Long>> deptPostMap = context.getDeptPostMap();
        Map<Long, String> postIdToNameMap = Optional.ofNullable(context.getPostIdToNameMap())
                .orElseGet(Collections::emptyMap);
        Map<String, Long> employeeNameMap = context.getEmployeeNameMap();

        Integer rowIndex = importDataVo.getRowIndex();
        String userName = importDataVo.getUserName();
        String inputDeptName = importDataVo.getDeptName();
        String inputPostName = importDataVo.getPostName();
        boolean hasDept = CharSequenceUtil.isNotBlank(inputDeptName);
        boolean hasPost = CharSequenceUtil.isNotBlank(inputPostName);

        if (!hasDept && !hasPost) {
            // 部门、岗位都没填：当前实现不做任何校验，显式记录以免日志无法归因
            resolveResult.addBothBlank();
            log.debug("员工导入部门岗位未填写: row={}, userName={}", rowIndex, userName);
            fillManagerInfo(importMessageMap, importDataVo, results, employeeNameMap);
            return;
        }
        if (!hasDept) {
            resolveResult.addDeptBlank();
        }
        if (!hasPost) {
            resolveResult.addPostBlank();
        }

        // 所属部门 (组织部门信息)
        // 如果是重复部门，则直接跳过
        if (hasDept) {
            String trimDeptName = inputDeptName.trim();
            if (duplicateDeptNames.contains(trimDeptName)) {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_DEPT_NAME_MULTIPLE), inputDeptName));
                resolveResult.addFail(DEPT_DUPLICATE_REASON,
                        buildDeptFailDetail(rowIndex, userName, inputDeptName, inputPostName,
                                "deptCountInOrg=" + duplicateDeptNames.size()
                                        + ", orgId=" + resolveResult.getOrgId()));
                // 部门无法确定时，仍按现有规则顺带校验岗位的存在性/唯一性
                validatePostWhenDeptUnresolved(importMessageMap, importDataVo, results,
                        duplicatePostName, postNameMap, resolveResult, rowIndex, userName,
                        inputDeptName, inputPostName);
            } else if (deptNameMap.containsKey(trimDeptName)) {
                Long deptId = deptNameMap.get(trimDeptName);
                importDataVo.setDeptId(deptId);
                resolveResult.addDeptHit();
                // 处理岗位名称 (组织岗位信息)
                if (hasPost) {
                    String trimPostName = inputPostName.trim();
                    if (duplicatePostName.contains(trimPostName)) {
                        results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POST_NAME_MULTIPLE), inputPostName));
                        resolveResult.addFail(POST_DUPLICATE_REASON,
                                buildPostFailDetail(rowIndex, userName, inputDeptName, inputPostName,
                                        "deptId=" + deptId + ", reason=岗位名称在系统中重名"));
                    } else if (postNameMap.containsKey(trimPostName)) {
                        Long postId = postNameMap.get(trimPostName);
                        List<Long> deptPostIds = deptPostMap.get(deptId);
                        if (CollUtil.isNotEmpty(deptPostIds) && deptPostIds.contains(postId)) {
                            importDataVo.setPostId(postId);
                            resolveResult.addPostHit();
                            log.debug("员工导入部门岗位解析成功: row={}, userName={}, deptName={}, postName={} -> deptId={}, postId={}",
                                    rowIndex, userName, inputDeptName, inputPostName, deptId, postId);
                        } else {
                            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POST_NOT_SUCH_IN_DEPT)));
                            resolveResult.addFail(POST_NOT_IN_DEPT_REASON,
                                    buildPostFailDetail(rowIndex, userName, inputDeptName, inputPostName,
                                            "deptId=" + deptId + ", postId=" + postId
                                                    + ", deptConfiguredPosts=" + formatDeptPosts(deptPostIds, postIdToNameMap)));
                        }
                    } else {
                        results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POST_NOT_EXIST), inputPostName));
                        resolveResult.addFail(POST_NOT_EXIST_REASON,
                                buildPostFailDetail(rowIndex, userName, inputDeptName, inputPostName,
                                        "deptId=" + deptId + ", reason=岗位名称在系统中不存在"));
                    }
                } else {
                    // 只填了部门、没填岗位：当前不产生任何用户提示，仅日志留痕
                    resolveResult.addPostNullButDeptPresent();
                    log.debug("员工导入仅有部门无岗位: row={}, userName={}, deptName={} -> deptId={}",
                            rowIndex, userName, inputDeptName, deptId);
                }
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_DEPT_NOT_EXIST), inputDeptName));
                resolveResult.addFail(DEPT_NOT_EXIST_REASON,
                        buildDeptFailDetail(rowIndex, userName, inputDeptName, inputPostName,
                                "orgId=" + resolveResult.getOrgId()));
                validatePostWhenDeptUnresolved(importMessageMap, importDataVo, results,
                        duplicatePostName, postNameMap, resolveResult, rowIndex, userName,
                        inputDeptName, inputPostName);
            }
        }

        fillManagerInfo(importMessageMap, importDataVo, results, employeeNameMap);
    }

    /**
     * 部门无法确定（重名 / 不存在）时，按现有规则顺带校验岗位的重名与存在性。
     */
    private static void validatePostWhenDeptUnresolved(Map<String, String> importMessageMap,
                                                       HrEmployeeImportDataVo importDataVo,
                                                       List<ImportResult> results,
                                                       List<String> duplicatePostName,
                                                       Map<String, Long> postNameMap,
                                                       HrEmployeeDeptPostResolveResult resolveResult,
                                                       Integer rowIndex, String userName,
                                                       String deptName, String inputPostName) {
        if (CharSequenceUtil.isBlank(inputPostName)) {
            return;
        }
        String trimPostName = inputPostName.trim();
        if (duplicatePostName.contains(trimPostName)) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POST_NAME_MULTIPLE), inputPostName));
            resolveResult.addFail(POST_DUPLICATE_REASON,
                    buildPostFailDetail(rowIndex, userName, deptName, inputPostName,
                            "reason=岗位名称在系统中重名, orgId=" + resolveResult.getOrgId()));
        } else if (!postNameMap.containsKey(trimPostName)) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_POST_NOT_EXIST), inputPostName));
            resolveResult.addFail(POST_NOT_EXIST_REASON,
                    buildPostFailDetail(rowIndex, userName, deptName, inputPostName,
                            "reason=岗位名称在系统中不存在, orgId=" + resolveResult.getOrgId()));
        }
    }

    /**
     * 直属主管 / 分属主管 解析。
     */
    private static void fillManagerInfo(Map<String, String> importMessageMap,
                                        HrEmployeeImportDataVo importDataVo,
                                        List<ImportResult> results,
                                        Map<String, Long> employeeNameMap) {
        // 直属主管 （员工档案）
        if (CharSequenceUtil.isNotBlank(importDataVo.getDirectManagerName())) {
            String trimDirectManagerName = importDataVo.getDirectManagerName().trim();
            if (employeeNameMap.containsKey(trimDirectManagerName)) {
                importDataVo.setDirectManagerId(employeeNameMap.get(trimDirectManagerName));
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_DIRECT_MANAGER_NOT_EXIST), importDataVo.getDirectManagerName()));
            }
        }

        // 分属主管 （员工档案）
        if (CharSequenceUtil.isNotBlank(importDataVo.getSubManagerName())) {
            String trimSubManagerName = importDataVo.getSubManagerName().trim();
            if (employeeNameMap.containsKey(trimSubManagerName)) {
                importDataVo.setSubManagerId(employeeNameMap.get(trimSubManagerName));
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_SUB_MANAGER_NOT_EXIST), importDataVo.getSubManagerName()));
            }
        }
    }

    private static String buildDeptFailDetail(Integer rowIndex, String userName, String deptName, String postName,
                                              String extra) {
        return "row=" + rowIndex + ", userName=" + userName + ", deptName=" + deptName
                + ", postName=" + postName + ", " + extra;
    }

    private static String buildPostFailDetail(Integer rowIndex, String userName, String deptName, String postName,
                                              String extra) {
        return buildDeptFailDetail(rowIndex, userName, deptName, postName, extra);
    }

    /**
     * 输出该部门已配置的岗位清单（ID:名称），便于判断是填错还是配置缺失。
     */
    private static String formatDeptPosts(List<Long> deptPostIds, Map<Long, String> postIdToNameMap) {
        if (CollUtil.isEmpty(deptPostIds)) {
            return "[]";
        }
        return deptPostIds.stream()
                .map(postId -> postId + ":" + postIdToNameMap.getOrDefault(postId, "未知"))
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private static void fillJobInfo(Map<String, String> importMessageMap, HrEmployeeImportDataVo
            importDataVo, List<ImportResult> results) {
        // 员工类型转换
        if (CharSequenceUtil.isNotBlank(importDataVo.getEmployeeTypeStr())) {
            HrJobNatureEnum hrJobNatureEnum = HrJobNatureEnum.getByDesc(importDataVo.getEmployeeTypeStr());
            if (hrJobNatureEnum != null) {
                importDataVo.setEmployeeType(hrJobNatureEnum.getVal());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_TYPE_UN_SUPPORT), importDataVo.getEmployeeTypeStr()));
            }
        }
        // 员工状态
        if (CharSequenceUtil.isNotBlank(importDataVo.getEmployeeStatusStr())) {
            HrEmploymentStatusEnum employmentStatusEnum = HrEmploymentStatusEnum.getByDesc(importDataVo.getEmployeeStatusStr());
            if (employmentStatusEnum != null) {
                importDataVo.setEmployeeStatus(employmentStatusEnum.getVal());
            } else {
                results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_STATUS_UN_SUPPORT), importDataVo.getEmployeeStatusStr()));
            }
        }
        // 入职日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getEntryDateStr());
            importDataVo.setEntryDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_ENTRY_DATE_ERROR), importDataVo.getEntryDateStr()));
        }
        // 转正日期
        try {
            DateTime parse = DateUtil.parse(importDataVo.getRegularDateStr());
            importDataVo.setRegularDate(parse);
        } catch (Exception e) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_REGULAR_DATE_ERROR), importDataVo.getRegularDateStr()));
        }
    }

    private static void validateEmployeeModuleInfo(Map<String, String> importMessageMap,
                                                   HrEmployeeImportDataVo importDataVo,
                                                   List<ImportResult> results) {
        // 工作信息
        boolean hasAnyJobValue = ObjectUtil.isNotNull(importDataVo.getEmployeeType())
                || ObjectUtil.isNotNull(importDataVo.getEmployeeStatus())
                || ObjectUtil.isNotNull(importDataVo.getRegularDate())
                || ObjectUtil.isNotNull(importDataVo.getWorkPhone())
                || ObjectUtil.isNotNull(importDataVo.getWorkEmail())
                || ObjectUtil.isNotNull(importDataVo.getWorkAddress())
                || ObjectUtil.isNotNull(importDataVo.getDirectManagerName())
                || ObjectUtil.isNotNull(importDataVo.getSubManagerName());
        boolean jobMissRequired = ObjectUtil.isNull(importDataVo.getEntryDate())
                || ObjectUtil.isNull(importDataVo.getDeptName())
                || ObjectUtil.isNull(importDataVo.getPostName());
        // 只要填了工作信息 → 3个核心字段必须完整
        if (hasAnyJobValue && jobMissRequired) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_JOB_INCOMPLETE)));
        }
        // 教育经历
        // 5个字段任意一个不为空
        boolean hasAnyEducationValue =
                ObjectUtil.isNotNull(importDataVo.getSchoolName())
                        || ObjectUtil.isNotNull(importDataVo.getEducationStartDate())
                        || ObjectUtil.isNotNull(importDataVo.getEducationEndDate())
                        || ObjectUtil.isNotNull(importDataVo.getEducationLevel())
                        || ObjectUtil.isNotNull(importDataVo.getEducationType());
        // 3个核心字段任意一个为空
        boolean educationMissRequired =
                ObjectUtil.isNull(importDataVo.getSchoolName())
                        || ObjectUtil.isNull(importDataVo.getEducationStartDate())
                        || ObjectUtil.isNull(importDataVo.getEducationEndDate());
        // 只要填了教育信息 → 3个核心字段必须完整
        if (hasAnyEducationValue && educationMissRequired) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_EDUCATION_INCOMPLETE)));
        }
        // 工作经历
        boolean hasAnyCompanyValue =
                ObjectUtil.isNotNull(importDataVo.getBeforeCompanyName())
                        || ObjectUtil.isNotNull(importDataVo.getBeforePostName())
                        || ObjectUtil.isNotNull(importDataVo.getLeaveReason())
                        || ObjectUtil.isNotNull(importDataVo.getBeforeWorkStartDate())
                        || ObjectUtil.isNotNull(importDataVo.getBeforeWorkEndDate());
        // 3个核心字段任意一个为空
        boolean companyMissRequired =
                ObjectUtil.isNull(importDataVo.getBeforeCompanyName())
                        || ObjectUtil.isNull(importDataVo.getBeforeWorkStartDate())
                        || ObjectUtil.isNull(importDataVo.getBeforeWorkEndDate());
        if (hasAnyCompanyValue && companyMissRequired) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_COMPANY_INCOMPLETE)));
        }
        // 合同信息
        boolean hasAnyContractValue =
                ObjectUtil.isNotNull(importDataVo.getContractCompany())
                        || ObjectUtil.isNotNull(importDataVo.getContractType())
                        || ObjectUtil.isNotNull(importDataVo.getContractStartDate())
                        || ObjectUtil.isNotNull(importDataVo.getContractEndDate());
        // 3个核心字段任意一个为空
        boolean contractMissRequired =
                ObjectUtil.isNull(importDataVo.getContractCompany())
                        || ObjectUtil.isNull(importDataVo.getContractStartDate())
                        || ObjectUtil.isNull(importDataVo.getContractEndDate());

        if (hasAnyContractValue && contractMissRequired) {
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.EMPLOYEE_CONTRACT_INCOMPLETE)));
        }
    }

    private void writeErrorExcel(SecurityUserInfo user, MultipartFile file, ImportProcess
            importProcess, ByteArrayOutputStream bos) {
        // 判断是否有错误数据需要生成错误Excel
        if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                && ImportResult.containErrorResult(r.getResults()))) {
            importProcess.setIsNeedErrorFile(Boolean.TRUE);
            importProcess.setErrorExcelFileName(file.getOriginalFilename());
            // 表头行索引：保持2（项目约定表头占2行，数据从第3行开始）
            importProcess.setHeadRowIndex(2);
            importProgressService.setProgress(importProcess);
            try {
                // 列数改为51（匹配AY列的实际列数）
                excelExportUtil.writeErrorExcel1(51, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                // 进度更新为85%（生成错误Excel完成的进度节点）
                importProcess.setProgress(85.0);
                importProgressService.setProgress(importProcess);
            } catch (IOException ex) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_IMPORT_FAILED, ex.getMessage());
            }
        }
    }

    public Boolean onboardCheck(String onboardPhone, String onboardEmail, Integer onBoardIdType, String onBoardIdNo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<String, Long> map = baseMapper.checkOnboardRepeat(user.getOrgId(), onboardPhone, onboardEmail, onBoardIdType, onBoardIdNo);
        if (map == null) {
            return true;
        }
        long hasPhone = map.get("has_phone");
        long hasEmail = map.get("has_email");
        long hasId = map.get("has_id");
        return hasPhone == 0 && hasEmail == 0 && hasId == 0;
    }

    /**
     * 根据本次入职申请建立员工档案，返回档案ID供本次入职面谈关联。
     *
     * @param onboardBase 已审批通过的入职申请
     * @return 本次新建的员工档案ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long generateEmployeeFromOnboard(HrEmployeeOnboardBase onboardBase) {
        SecurityUserInfo user = SecurityUtil.getUser();
        attendancePersonnel.lock(user.getTenantId(), user.getOrgId());
        HrEmployeeFileBase empBase = new HrEmployeeFileBase();
        long empId = IdWorker.getId();
        empBase.setId(empId);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_FILE, BizSourceBillTypeEnum.EMPLOYEE_FILE,
                empId, null, user.getOrgId(), user.getTenantId());
        empBase.setEmployeeCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        empBase.setEmployeeName(onboardBase.getEmployeeName());
        empBase.setPhone(onboardBase.getPhone());
        empBase.setPersonalEmail(onboardBase.getPersonalEmail());
        empBase.setOrgId(user.getOrgId());
        save(empBase);
        HrEmployeeFileJob employeeFileJob = new HrEmployeeFileJob();
        employeeFileJob.setEmployeeId(empId);
        employeeFileJob.setEntryDate(onboardBase.getOnboardTime());
        employeeFileJob.setEmployeeStatus(1);
        employeeFileJob.setOrgId(user.getOrgId());
        employeeFileJobService.save(employeeFileJob);
        jobHistoryService.addEmployeeJobHistory(employeeFileJob);
        HrEmployeeFileDeptPost deptPost = new HrEmployeeFileDeptPost();
        deptPost.setEmployeeId(empId);
        deptPost.setDeptId(onboardBase.getDeptId());
        deptPost.setPostId(onboardBase.getPostId());
        deptPost.setIsMain(Boolean.TRUE);
        deptPost.setOrgId(user.getOrgId());
        employeeFileDeptPostService.save(deptPost);
        // 证件信息
        HrEmployeeFileCredential credential = new HrEmployeeFileCredential();
        credential.setEmployeeId(empId);
        credential.setIdType(onboardBase.getIdType());
        credential.setIdNo(onboardBase.getIdNo());
        credential.setOrgId(user.getOrgId());
        credentialService.save(credential);
        attendancePersonnel.refresh(user.getTenantId(), user.getOrgId(), List.of(empId));
        return empId;
    }

    public HrEmployeeFileBase getByEmployeeId(Long employeeId) {
        return baseMapper.getByEmployeeId(employeeId);
    }

    /**
     * 获取业务单据编码（文件管理-员工照片展示工号）
     *
     * @param ids 员工档案主键集合
     * @return 业务信息集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<HrEmployeeFileBase> manages = this.list(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .in(HrEmployeeFileBase::getId, ids));
        for (HrEmployeeFileBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getEmployeeCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }
}
