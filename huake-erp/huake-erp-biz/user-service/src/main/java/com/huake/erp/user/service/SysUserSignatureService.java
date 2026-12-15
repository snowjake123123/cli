package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.dao.SysFileRelatedMapper;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysAccountMapper;
import com.huake.erp.user.entity.SysAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 用户签名保存、归属校验与考勤凭证签名留存。
 *
 * @author sunxk
 * @since 2026-11-16
 */
@Slf4j
@Service
public class SysUserSignatureService {

    @Resource
    private SysFileRelatedMapper fileRelatedMapper;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysAccountMapper accountMapper;

    /**
     * 个人资料和签名设置共用此业务入口，通用文件服务不承载签名校验。
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveAccountFiles(SysAccount account, List<BizFileReq> requests) {
        if (CollUtil.isEmpty(requests)) {
            return;
        }
        boolean signatureChanged = false;
        for (BizFileReq request : requests) {
            if (!JHLongUtil.isNotNullOrZero(request.getObjId())) {
                request.setObjId(account.getAccountId());
            }
            if (Objects.equals(request.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())
                    && (CollUtil.isNotEmpty(request.getAddFileList()) || CollUtil.isNotEmpty(request.getDeleteIdList())
                    || CollUtil.isNotEmpty(request.getUpdateFileList()))) {
                requireOwnAccount(account.getAccountId());
                signatureChanged = true;
            }
        }
        // 只在个人签名业务内整批检查，避免头像请求夹带其他员工的签名关联ID。
        checkSignatureChanges(requests);
        sysFileService.updateFileRelated(requests, account.getAccountId());
        if (signatureChanged) {
            List<BizFileResp> signatures = fileRelatedSearchService.getFullFileByObjIdAndObjType(account.getAccountId(),
                    FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType());
            Long signatureId = signatures.stream().map(BizFileResp::getRelatedId).max(Long::compareTo).orElse(null);
            account.setElectronicSignature(signatureId);
            // 删除签名时显式置空，避免MyBatis-Plus跳过null而保留失效引用。
            accountMapper.update(null, new LambdaUpdateWrapper<SysAccount>()
                    .eq(SysAccount::getAccountId, account.getAccountId())
                    .set(SysAccount::getElectronicSignature, signatureId));
        }
    }

    /**
     * 返回真实登录人的账号，禁止检查其他员工账号时维护签名或代确认。
     */
    public Long requireSelfAccount() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long accountId = user == null ? null : user.getAccountId();
        // 账号级签名允许本人跨组织使用；同账号切组织不等于代操作。
        if (simpleUser == null || !JHLongUtil.isNotNullOrZero(simpleUser.getUserId())
                || !JHLongUtil.isNotNullOrZero(accountId)
                || !Objects.equals(accountId, simpleUser.getOriginalAccountId())) {
            throw new ServiceException(FileErrorCode.SIGNATURE_SELF_ONLY);
        }
        return accountId;
    }

    /**
     * 签名对象关联的是账号ID，不能以员工ID、用户ID或数据权限代替归属校验。
     */
    public void requireOwnAccount(Long accountId) {
        if (!Objects.equals(requireSelfAccount(), accountId)) {
            throw new ServiceException(FileErrorCode.SIGNATURE_SELF_ONLY);
        }
    }

    /**
     * 确认前核对实际签名关联的账号、租户和类型。
     */
    public void requireOwnedSignature(SysFileRelated signature) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long accountId = requireSelfAccount();
        if (signature == null
                || !Objects.equals(signature.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())
                || !Objects.equals(signature.getTenantId(), simpleUser.getTenantId())
                || !Objects.equals(signature.getObjId(), accountId)) {
            throw new ServiceException(FileErrorCode.SIGNATURE_REFERENCE_INVALID);
        }
    }

    /**
     * 仅核查签名业务提交的资料附件，防止伪造类型夹带他人签名或凭证关联。
     */
    private void checkSignatureChanges(List<BizFileReq> requests) {
        Set<Long> relatedIds = new HashSet<>();
        for (BizFileReq request : requests) {
            if (CollUtil.isNotEmpty(request.getDeleteIdList())) {
                relatedIds.addAll(request.getDeleteIdList());
            }
            if (CollUtil.isNotEmpty(request.getUpdateFileList())) {
                rejectVersionUpdate(request.getObjType());
                for (SysFileRelated update : request.getUpdateFileList()) {
                    relatedIds.add(update.getRelatedId());
                    // 历史签名不能原位修改，其他附件也不能通过更新转换为签名。
                    rejectVersionUpdate(update.getObjType());
                }
            }
        }
        relatedIds.remove(null);
        Map<Long, SysFileRelated> existing = relatedIds.isEmpty()
                ? Map.of() : fileRelatedMapper.getFileRelatedIdMap(relatedIds);
        for (SysFileRelated related : existing.values()) {
            checkExisting(related);
        }
        for (BizFileReq request : requests) {
            if (CollUtil.isNotEmpty(request.getUpdateFileList())) {
                for (SysFileRelated update : request.getUpdateFileList()) {
                    SysFileRelated stored = existing.get(update.getRelatedId());
                    if (stored != null) {
                        rejectVersionUpdate(stored.getObjType());
                    }
                }
            }
            if (CollUtil.isEmpty(request.getAddFileList()) && CollUtil.isEmpty(request.getUpdateFileList())
                    && CollUtil.isEmpty(request.getDeleteIdList())) {
                continue;
            }
            checkObject(request.getObjType(), request.getObjId());
            if (Objects.equals(request.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
                if (CollUtil.isNotEmpty(request.getAddFileList())) {
                    for (SysFileRelated added : request.getAddFileList()) {
                        // 新签名版本只允许服务端生成关联ID，不能复用已确认过的版本号。
                        added.setRelatedId(null);
                    }
                }
                log.info("signature change requested, operator={}, accountId={}, deleteRelatedIds={}",
                        SecurityUtil.getSimpleUser().getUserId(), request.getObjId(), request.getDeleteIdList());
            }
        }
    }

    /**
     * 确认专用留存入口，仅复制服务端已核验的本人签名，不对外提供通用历史签名写入。
     */
    @Transactional(rollbackFor = Exception.class)
    public void retainCertificateSignature(Long certId, SysFileRelated signature) {
        requireOwnedSignature(signature);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysFileRelated retained = new SysFileRelated();
        retained.setRelatedId(IdWorker.getId());
        retained.setFileId(signature.getFileId());
        retained.setFileName(signature.getFileName());
        retained.setObjFileName(signature.getObjFileName());
        retained.setFileBytes(signature.getFileBytes());
        retained.setObjType(FileObjTypeEnum.HR_ATT_CONFIRM_CERT_SIGNATURE.getObjType());
        retained.setObjId(certId);
        retained.setTenantId(simpleUser.getTenantId());
        retained.setOrgId(simpleUser.getOrgId());
        retained.setCreateBy(simpleUser.getUserId());
        retained.setCreateTime(new Date());
        fileRelatedMapper.insertBatch(List.of(retained));
        log.info("certificate signature retained, operator={}, subjectUserId={}, certId={}, signatureVersion={}",
                simpleUser.getOriginalUserId(), simpleUser.getUserId(), certId, signature.getRelatedId());
    }

    /**
     * 核对新增关联对象，普通业务附件沿用原有处理。
     */
    private void checkObject(Integer objType, Long objId) {
        if (Objects.equals(objType, FileObjTypeEnum.HR_ATT_CONFIRM_CERT_SIGNATURE.getObjType())) {
            throw new ServiceException(FileErrorCode.CERT_SIGNATURE_READ_ONLY);
        }
        if (Objects.equals(objType, FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
            requireOwnAccount(objId);
        }
    }

    /**
     * 对实际被删除的关联逐条校验，不能信任请求声明的所属对象。
     */
    private void checkExisting(SysFileRelated stored) {
        checkObject(stored.getObjType(), stored.getObjId());
        if (Objects.equals(stored.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
            requireOwnedSignature(stored);
            log.info("signature association mutation requested, operator={}, accountId={}, signatureVersion={}",
                    SecurityUtil.getSimpleUser().getOriginalUserId(), stored.getObjId(), stored.getRelatedId());
        }
    }

    /**
     * 签名内容及版本关联一经建立不可原位覆盖，只能新增版本。
     */
    private void rejectVersionUpdate(Integer objType) {
        if (Objects.equals(objType, FileObjTypeEnum.HR_ATT_CONFIRM_CERT_SIGNATURE.getObjType())) {
            throw new ServiceException(FileErrorCode.CERT_SIGNATURE_READ_ONLY);
        }
        if (Objects.equals(objType, FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
            throw new ServiceException(FileErrorCode.SIGNATURE_VERSION_IMMUTABLE);
        }
    }
}
