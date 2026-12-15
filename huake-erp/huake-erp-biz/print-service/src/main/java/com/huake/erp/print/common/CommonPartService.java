package com.huake.erp.print.common;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysOrganizationVo;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 所有单据共用的打印数据：公司、制单人、打印信息、审批记录、印章。模板没用到的部分不取。
 *
 * @author kian
 * @since 2026-11-02
 */
@Service
public class CommonPartService {

    private static final String DATE_TIME = "yyyy-MM-dd HH:mm";
    private static final String SYSTEM_NAME_EN = "System";

    @Resource
    private PrintEnglish english;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintSealPolicy sealPolicy;

    /**
     * 组装共用部分（组织信息只查一次，公司和印章共用）
     *
     * @param docCode 单据编码
     * @param owner   单据上的组织、制单人、审批信息
     * @param request 打印请求（模板用到的字段）
     * @return 共用部分
     */
    public PrintCommon common(String docCode, PrintOwner owner, PrintRequest request) {
        boolean withSeals = request.uses("seals") && sealPolicy.allowed(docCode, owner);
        SysOrganizationVo org = request.uses("org") || withSeals ? organization(owner.orgId()) : null;
        // 组织没有 Logo、印章文件时为空表；用可变表，按空的关联 ID 取值时返回空而不是报错
        Map<Long, String> files = org == null ? new HashMap<>() : orgFiles(org);
        BankInfo bank = owner.bank() == null ? new BankInfo(null, null, null, null, null) : owner.bank();
        CompanyPart company = org == null || !request.uses("org") ? null : new CompanyPart(
                org.getOrgName(),
                PrintText.en(org.getOrgName(), org.getOrgNameEn()),
                org.getAddressCn(),
                PrintText.en(org.getAddressCn(), org.getAddressEn()),
                org.getPhone(),
                org.getFax(),
                org.getEmail(),
                org.getWebsite(),
                files.get(org.getLogoRelatedId()),
                bank.text(), bank.accountName(), bank.bankName(), bank.account(), bank.swift(), bank.address());
        PreparerPart preparer = request.uses("preparer") ? preparer(owner.preparedBy(), request) : null;
        String printedBy = SecurityUtil.getUser().getRealName();
        PrintMeta meta = new PrintMeta(printedBy, request.uses("meta.printedBy") ? printedByEn(printedBy) : printedBy,
                DateUtil.format(new Date(), DATE_TIME));
        List<ApprovalRecord> approvals = request.uses("approvals") ? approvals(owner.approvalId(), request) : List.of();
        return new PrintCommon(company, preparer, meta, approvals, withSeals ? seals(org, files) : null);
    }

    /**
     * 印章：取单据所属组织在「公司管理」里的章，只放上传了的。不给章（PrintSealPolicy）时打印数据里没有印章，模板上的章不显示
     */
    private Map<String, String> seals(SysOrganizationVo org, Map<Long, String> files) {
        if (org == null) {
            return null;
        }
        Map<String, Long> related = new LinkedHashMap<>();
        related.put(SealCode.OFFICIAL.getCode(), org.getOfficialSealRelatedId());
        related.put(SealCode.CONTRACT.getCode(), org.getContractualOfficialSealRelatedId());
        related.put(SealCode.FINANCE.getCode(), org.getFinancialSealRelatedId());
        related.put(SealCode.CUSTOM1.getCode(), org.getCustomSeal1RelatedId());
        related.put(SealCode.CUSTOM2.getCode(), org.getCustomSeal2RelatedId());
        related.put(SealCode.CUSTOM3.getCode(), org.getCustomSeal3RelatedId());
        Map<String, String> seals = new LinkedHashMap<>();
        related.forEach((code, id) -> {
            if (id != null && files.containsKey(id)) {
                seals.put(code, files.get(id));
            }
        });
        return seals;
    }

    private SysOrganizationVo organization(Long orgId) {
        return JHLongUtil.isNotNullOrZero(orgId) ? sysOrganizationService.queryById(orgId) : null;
    }

    /**
     * 组织的 Logo、印章：组织详情里的路径是相对路径，按文件关联 ID 找到文件、一次查出完整地址（与前端显示同一口径）
     *
     * @param org 组织详情
     * @return 文件关联 ID → 访问地址
     */
    private Map<Long, String> orgFiles(SysOrganizationVo org) {
        if (CollUtil.isEmpty(org.getFileResp())) {
            return new HashMap<>();
        }
        Map<Long, Long> fileIdByRelated = new HashMap<>();
        org.getFileResp().forEach(f -> fileIdByRelated.putIfAbsent(f.getRelatedId(), f.getFileId()));
        Map<Long, String> urls = imageService.fileUrls(fileIdByRelated.values());
        Map<Long, String> out = new HashMap<>();
        fileIdByRelated.forEach((related, fileId) -> {
            if (related != null && urls.containsKey(fileId)) {
                out.put(related, urls.get(fileId));
            }
        });
        return out;
    }

    /** 打印人的英文名（没填时用中文名） */
    private String printedByEn(String realName) {
        SysUser user = sysUserService.getById(SecurityUtil.getUser().getUserId());
        return PrintText.en(realName, user == null ? null : user.getUserEnName());
    }

    private PreparerPart preparer(Long userId, PrintRequest request) {
        if (Objects.equals(userId, CommonConstants.SYSTEM_BY)) {
            return new PreparerPart(CommonConstants.SYSTEM_NAME, SYSTEM_NAME_EN, null, null, null);
        }
        if (!JHLongUtil.isNotNullOrZero(userId)) {
            return null;
        }
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return null;
        }
        return new PreparerPart(user.getRealName(), PrintText.en(user.getRealName(), user.getUserEnName()),
                user.getPhoneNumber(), user.getUserEmail(), request.uses("preparer.signature") ? signature(userId) : null);
    }

    /** 最近一次审批流程里同意的记录，按审批时间排序；系统自动处理的不算；模板用到 approvals.signature 时才批量查电子签名 */
    private List<ApprovalRecord> approvals(Long formId, PrintRequest request) {
        List<PcsAppRecordDetailResp> records = hiExecutionService.getAppDataRecordDetails(formId);
        if (CollUtil.isEmpty(records)) {
            return List.of();
        }
        Long latest = records.stream().filter(r -> r.getExecutionId() != null)
                .max(Comparator.comparing(CommonPartService::sortTime, Comparator.nullsFirst(Date::compareTo)))
                .map(PcsAppRecordDetailResp::getExecutionId).orElse(null);
        List<PcsAppRecordDetailResp> agreed = records.stream()
                .filter(r -> Objects.equals(r.getExecutionId(), latest))
                .filter(r -> !Objects.equals(r.getAppUserId(), CommonConstants.SYSTEM_BY))
                .filter(r -> r.getAppTime() != null)
                .filter(r -> Objects.equals(r.getApproveResultCode(), PcsApproveResultEnum.AGREED.getCode()))
                .sorted(Comparator.comparing(CommonPartService::sortTime, Comparator.nullsLast(Date::compareTo)))
                .toList();
        if (agreed.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = agreed.stream().map(PcsAppRecordDetailResp::getAppUserId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        Map<Long, String> en = english.users(userIds);
        Map<Long, String> signatures = request.uses("approvals.signature") ? signatures(userIds) : Map.of();
        return agreed.stream()
                .map(r -> new ApprovalRecord(r.getDisplayName(), r.getAppUser(),
                        PrintText.en(r.getAppUser(), en.get(r.getAppUserId())), r.getComment(),
                        DateUtil.format(r.getAppTime(), DATE_TIME), signatures.get(r.getAppUserId())))
                .toList();
    }

    private static Date sortTime(PcsAppRecordDetailResp r) {
        return r.getCreateTime() != null ? r.getCreateTime() : r.getAppTime();
    }

    /** 单个用户的电子签名（个人设置里上传，按关联 ID 取文件路径再转访问地址） */
    private String signature(Long userId) {
        if (!JHLongUtil.isNotNullOrZero(userId)) {
            return null;
        }
        return imageService.url(sysUserService.getElectronicSignature(userId));
    }

    /** 批量取审批人电子签名地址（避免逐条 N+1 查询） */
    private Map<Long, String> signatures(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> raw = sysUserService.batchGetElectronicSignatureByUserIds(userIds);
        Map<Long, String> out = new HashMap<>();
        raw.forEach((userId, path) -> {
            String url = imageService.url(path);
            if (url != null) {
                out.put(userId, url);
            }
        });
        return out;
    }

}
