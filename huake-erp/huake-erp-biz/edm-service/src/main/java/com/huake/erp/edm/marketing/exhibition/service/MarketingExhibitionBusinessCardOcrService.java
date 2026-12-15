package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionPlanMapper;
import com.huake.erp.edm.marketing.exhibition.ocr.JhAiBusinessCardOcrClient;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrContactResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRawResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRequest;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileByteSizeConvert;
import com.huake.erp.file.util.MimeTypeUtils;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.enums.MarketingExhibitionCardOcrStatusEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitCardOcrReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitCardOcrRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitContactOcrRespVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * 展会营销名片 OCR 预识别服务。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Slf4j
@Service
public class MarketingExhibitionBusinessCardOcrService {

    private static final int DEFAULT_MAX_IMAGE_SIZE_MB = 10;
    private static final Map<String, String> IMAGE_TYPES = Map.of("jpg", MimeTypeUtils.IMAGE_JPEG, "jpeg", MimeTypeUtils.IMAGE_JPEG,
            "png", MimeTypeUtils.IMAGE_PNG, "webp", "image/webp", "bmp", MimeTypeUtils.IMAGE_BMP);

    @Resource
    private MarketingExhibitionPlanMapper planMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Resource
    private JhAiBusinessCardOcrClient ocrClient;

    /**
     * 识别名片并返回表单预填草稿。
     *
     * @param reqVo OCR入参
     * @return OCR预填草稿
     */
    public MarketingExhibitionVisitCardOcrRespVo recognize(MarketingExhibitionVisitCardOcrReqVo reqVo) {
        validateReq(reqVo);
        SecurityUserInfo user = SecurityUtil.authenticatedOrgUser();
        if (user == null) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION);
        }
        requirePlan(reqVo.getPlanId(), user);
        SysFile cardFile = requireCardFile(reqVo.getCardFileId(), user, DEFAULT_MAX_IMAGE_SIZE_MB);
        BusinessCardOcrRawResult rawResult;
        try {
            rawResult = ocrClient.recognize(buildRequest(reqVo, cardFile, user), user);
        } catch (JhAiException e) {
            if (e.sceneUnavailable()) {
                // AI 平台没开通名片识别：前端按「未启用」处理，照常手工录入
                return disabledResp(reqVo.getCardFileId(), JhAiBusinessCardOcrClient.PROVIDER);
            }
            // 积分不足、AI 繁忙等：提示原样展示
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_AI_FAILED, e.getMessage());
        }
        return toResp(reqVo.getCardFileId(), rawResult);
    }

    private void validateReq(MarketingExhibitionVisitCardOcrReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_SAVE_PARAM_EMPTY);
        }
        if (Objects.isNull(reqVo.getCardFileId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_FILE_ID_EMPTY);
        }
        if (Objects.isNull(reqVo.getPlanId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_PLAN_EMPTY);
        }
    }

    private MarketingExhibitionVisitCardOcrRespVo disabledResp(Long cardFileId, String provider) {
        MarketingExhibitionVisitCardOcrRespVo respVo = new MarketingExhibitionVisitCardOcrRespVo();
        respVo.setCardFileId(cardFileId);
        respVo.setOcrStatus(MarketingExhibitionCardOcrStatusEnum.DISABLED.name());
        respVo.setProvider(provider);
        respVo.setContactList(Collections.emptyList());
        return respVo;
    }

    private MarketingExhibitionPlan requirePlan(Long planId, SecurityUserInfo user) {
        MarketingExhibitionPlan plan = planMapper.selectOne(new LambdaQueryWrapper<MarketingExhibitionPlan>()
                .eq(MarketingExhibitionPlan::getId, planId)
                .eq(MarketingExhibitionPlan::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionPlan::getOrgId, user.getOrgId()));
        if (Objects.isNull(plan)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION);
        }
        return plan;
    }

    private SysFile requireCardFile(Long cardFileId, SecurityUserInfo user, int maxImageSizeMb) {
        SysFile file = sysFileService.getFileByFileId(cardFileId);
        if (file == null || !belongsToOrganization(cardFileId, file, user)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_FILE_NOT_EXIST);
        }
        validateImageSize(file, maxImageSizeMb);
        return file;
    }

    /** 已归档的附件按关联记录授权，预识别时按上传目录授权。 */
    private boolean belongsToOrganization(Long fileId, SysFile file, SecurityUserInfo user) {
        if (sysFileRelatedService.count(new LambdaQueryWrapper<SysFileRelated>()
                .eq(SysFileRelated::getFileId, fileId).eq(SysFileRelated::getTenantId, user.getTenantId())
                .eq(SysFileRelated::getOrgId, user.getOrgId())) > 0) {
            return true;
        }
        String path = file.getFileStoragePath();
        if (CharSequenceUtil.isBlank(path)) {
            return false;
        }
        // 未归档的文件只能凭存储后端的真实对象键授权。外链和独立 filePath 需要有归档关系。
        boolean storedObject = FileConstant.FILE_OSS.equals(file.getFileSourceType())
                || FileConstant.FILE_MINIO.equals(file.getFileSourceType());
        if (!storedObject) {
            return false;
        }
        boolean unsafePath = path.contains("..") || path.contains("%") || path.contains("\\") || path.startsWith("//");
        if (unsafePath) {
            return false;
        }
        String key = path.startsWith("/") ? path.substring(1) : path;
        return key.startsWith(user.getTenantId() + "/" + user.getOrgId() + "/");
    }

    private String requireImageExt(SysFile file) {
        String ext = normalizeExt(file.getFileExt());
        if (CharSequenceUtil.isBlank(ext)) {
            ext = normalizeExt(FileNameUtil.extName(file.getFileRealName()));
        }
        if (CharSequenceUtil.isBlank(ext)) {
            ext = normalizeExt(FileNameUtil.extName(file.getFileStoragePath()));
        }
        if (CharSequenceUtil.isBlank(ext) || !IMAGE_TYPES.containsKey(ext)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_FILE_TYPE_INVALID);
        }
        return ext;
    }

    private String normalizeExt(String ext) {
        return CharSequenceUtil.isBlank(ext) ? null : ext.toLowerCase(Locale.ROOT).replace(".", "");
    }

    private void validateImageSize(SysFile file, int maxImageSizeMb) {
        long fileBytes = Objects.nonNull(file.getFileBytes()) ? file.getFileBytes() : FileByteSizeConvert.parse(file.getFileSize());
        if (fileBytes > 0 && fileBytes > maxImageSizeMb * 1024L * 1024L) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_FILE_SIZE_LIMIT, maxImageSizeMb);
        }
    }

    private BusinessCardOcrRequest buildRequest(MarketingExhibitionVisitCardOcrReqVo reqVo, SysFile file, SecurityUserInfo user) {
        String ext = requireImageExt(file);
        String imageUrl = resolveImageUrl(file);
        if (CharSequenceUtil.isBlank(imageUrl)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_FILE_NOT_EXIST);
        }
        BusinessCardOcrRequest request = new BusinessCardOcrRequest();
        String fileKey = CharSequenceUtil.blankToDefault(file.getFileStoragePath(), "file-id-" + reqVo.getCardFileId());
        request.setRequestId(requestId(user, fileKey, UserLocaleContextHolder.getLocale().toLanguageTag()));
        request.setCardFileId(reqVo.getCardFileId());
        request.setFileName(file.getFileRealName());
        request.setFileExt(ext);
        request.setMimeType(IMAGE_TYPES.get(ext));
        request.setImageUrl(imageUrl);
        return request;
    }

    /** AI 接口限制请求号最多 64 字符，保留当前租户和组织前缀，余下位置使用文件和语言的摘要。 */
    static String requestId(SecurityUserInfo user, String fileKey, String language) {
        String prefix = "card-ocr-" + user.getTenantId() + "-" + user.getOrgId() + "-";
        return prefix + DigestUtil.sha256Hex(fileKey + language).substring(0, 64 - prefix.length());
    }

    private String resolveImageUrl(SysFile file) {
        try {
            return file.getFilePath();
        } catch (Exception e) {
            log.warn("Resolve business card OCR image url failed, fileId={}", file.getFileId(), e);
            return null;
        }
    }

    private MarketingExhibitionVisitCardOcrRespVo toResp(Long cardFileId, BusinessCardOcrRawResult rawResult) {
        MarketingExhibitionVisitCardOcrRespVo respVo = new MarketingExhibitionVisitCardOcrRespVo();
        respVo.setCardFileId(cardFileId);
        respVo.setOcrStatus(rawResult.getOcrStatus());
        respVo.setProvider(rawResult.getProvider());
        respVo.setConfidence(rawResult.getConfidence());
        respVo.setCompanyName(cleanText(rawResult.getCompanyName()));
        respVo.setCompanyWebsite(cleanText(rawResult.getCompanyWebsite()));
        respVo.setCompanyAddress(cleanText(rawResult.getCompanyAddress()));
        respVo.setRawText(rawResult.getRawText());
        respVo.setContactList(toContacts(rawResult.getContacts()));
        return respVo;
    }

    private List<MarketingExhibitionVisitContactOcrRespVo> toContacts(List<BusinessCardOcrContactResult> contacts) {
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyList();
        }
        return contacts.stream()
                .filter(item -> Objects.nonNull(item) && hasContactValue(item))
                .map(item -> {
                    MarketingExhibitionVisitContactOcrRespVo respVo = new MarketingExhibitionVisitContactOcrRespVo();
                    respVo.setContactName(cleanText(item.getName()));
                    respVo.setPositionName(cleanText(item.getPosition()));
                    respVo.setMobile(cleanText(item.getMobile()));
                    respVo.setTelephone(cleanText(item.getTelephone()));
                    respVo.setEmail(cleanText(item.getEmail()));
                    respVo.setGender(null);
                    respVo.setWorkPhone(null);
                    return respVo;
                })
                .collect(Collectors.collectingAndThen(Collectors.toList(), list -> {
                    for (int i = 0; i < list.size(); i++) {
                        list.get(i).setSort(i);
                        list.get(i).setPrimaryFlag(i == 0 ? 1 : 0);
                    }
                    return list;
                }));
    }

    private boolean hasContactValue(BusinessCardOcrContactResult item) {
        return CharSequenceUtil.isNotBlank(item.getName())
                || CharSequenceUtil.isNotBlank(item.getPosition())
                || CharSequenceUtil.isNotBlank(item.getMobile())
                || CharSequenceUtil.isNotBlank(item.getTelephone())
                || CharSequenceUtil.isNotBlank(item.getEmail());
    }

    private String cleanText(String text) {
        return CharSequenceUtil.isBlank(text) ? null : CharSequenceUtil.trim(text);
    }
}
