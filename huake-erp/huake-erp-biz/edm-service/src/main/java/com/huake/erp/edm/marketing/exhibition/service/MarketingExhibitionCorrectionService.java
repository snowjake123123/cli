package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.InternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionCorrectionMapper;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionCorrection;
import com.huake.erp.model.edm.enums.MarketingExhibitionCorrectionErrorTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionCorrectionMailStatusEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionCorrectionStatusEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionCorrectionSubmitReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionCorrectionSubmitRespVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 展会纠错服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Slf4j
@Service
public class MarketingExhibitionCorrectionService extends ServiceImpl<MarketingExhibitionCorrectionMapper, MarketingExhibitionCorrection> {

    private static final String MAIL_RECEIVERS_PARAM_KEY = "marketing.exhibition.correction.mail-receivers";

    private static final int ERROR_DESCRIPTION_MAX_LENGTH = 1000;

    @Resource
    private MarketingExhibitionService exhibitionService;

    @Resource
    private InternalMailConfig internalMailConfig;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 提交展会纠错并发送内部邮件。
     *
     * @param reqVo 纠错入参
     * @return 纠错结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionCorrectionSubmitRespVo submit(MarketingExhibitionCorrectionSubmitReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validateReq(reqVo);
        MarketingExhibition exhibition = exhibitionService.requireExhibition(reqVo.getExhibitionId());
        MarketingExhibitionCorrection correction = buildCorrection(reqVo, simpleUser);
        save(correction);
        Integer mailStatus = sendCorrectionMail(correction, exhibition, simpleUser);
        MarketingExhibitionCorrectionSubmitRespVo respVo = new MarketingExhibitionCorrectionSubmitRespVo();
        respVo.setCorrectionId(correction.getId());
        respVo.setCorrectionStatus(correction.getStatus());
        respVo.setMailStatus(mailStatus);
        return respVo;
    }

    /**
     * 校验并规范化纠错提交参数。
     *
     * @param reqVo 纠错入参
     */
    private void validateReq(MarketingExhibitionCorrectionSubmitReqVo reqVo) {
        if (Objects.isNull(reqVo)
                || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())
                || CollUtil.isEmpty(reqVo.getErrorTypes())
                || reqVo.getErrorTypes().stream()
                        .anyMatch(errorType -> !MarketingExhibitionCorrectionErrorTypeEnum.contains(errorType))) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CORRECTION_ERROR_TYPE_INVALID);
        }
        // 错误详情为选填项，统一将空值和纯空白内容规范化为空字符串。
        String errorDescription = Objects.toString(CharSequenceUtil.trim(reqVo.getErrorDescription()), "");
        if (errorDescription.length() > ERROR_DESCRIPTION_MAX_LENGTH) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        reqVo.setErrorTypes(reqVo.getErrorTypes().stream().distinct().toList());
        reqVo.setErrorDescription(errorDescription);
    }

    /**
     * 构建纠错记录。
     *
     * @param reqVo 纠错入参
     * @param simpleUser 当前用户
     * @return 纠错记录
     */
    private MarketingExhibitionCorrection buildCorrection(MarketingExhibitionCorrectionSubmitReqVo reqVo, SimpleUserInfo simpleUser) {
        MarketingExhibitionCorrection correction = new MarketingExhibitionCorrection();
        correction.setId(IdWorker.getId());
        correction.setExhibitionId(reqVo.getExhibitionId());
        correction.setErrorTypes(JSON.toJSONString(reqVo.getErrorTypes()));
        correction.setErrorDescription(reqVo.getErrorDescription());
        correction.setStatus(MarketingExhibitionCorrectionStatusEnum.PENDING.getCode());
        correction.setEmailSendStatus(MarketingExhibitionCorrectionMailStatusEnum.WAIT_SEND.getCode());
        correction.setOrgId(simpleUser.getOrgId());
        return correction;
    }

    /**
     * 发送纠错邮件并更新发送状态。
     *
     * @param correction 纠错记录
     * @param exhibition 展会信息
     * @param simpleUser 当前用户
     * @return 邮件发送状态
     */
    private Integer sendCorrectionMail(MarketingExhibitionCorrection correction,
                                       MarketingExhibition exhibition,
                                       SimpleUserInfo simpleUser) {
        try {
            List<String> receivers = getMailReceivers(simpleUser);
            if (CollUtil.isEmpty(receivers)) {
                markMailStatus(correction.getId(), MarketingExhibitionCorrectionMailStatusEnum.FAILED);
                return MarketingExhibitionCorrectionMailStatusEnum.FAILED.getCode();
            }
            MailAccount mailAccount = new NotifyMailAccount(internalMailConfig, passwordEncoder, 10000L);
            String errorTypeNames = buildErrorTypeNames(correction.getErrorTypes());
            MailUtil.send(mailAccount, receivers, buildSubject(exhibition),
                    buildContent(exhibition, correction, errorTypeNames), false);
            markMailStatus(correction.getId(), MarketingExhibitionCorrectionMailStatusEnum.SENT);
            return MarketingExhibitionCorrectionMailStatusEnum.SENT.getCode();
        } catch (Exception e) {
            log.warn("展会纠错邮件发送失败，correctionId={}", correction.getId(), e);
            markMailStatus(correction.getId(), MarketingExhibitionCorrectionMailStatusEnum.FAILED);
            return MarketingExhibitionCorrectionMailStatusEnum.FAILED.getCode();
        }
    }

    private void markMailStatus(Long correctionId, MarketingExhibitionCorrectionMailStatusEnum mailStatusEnum) {
        update(new LambdaUpdateWrapper<MarketingExhibitionCorrection>()
                .set(MarketingExhibitionCorrection::getEmailSendStatus, mailStatusEnum.getCode())
                .set(MarketingExhibitionCorrection::getEmailSendTime, new Date())
                .eq(MarketingExhibitionCorrection::getId, correctionId));
    }

    private List<String> getMailReceivers(SimpleUserInfo simpleUser) {
        List<String> configuredReceivers = getReceiversFromParam(simpleUser);
        if (CollUtil.isNotEmpty(configuredReceivers)) {
            return configuredReceivers;
        }
        if (ArrayUtil.isEmpty(internalMailConfig.getTo())) {
            return Collections.emptyList();
        }
        return Arrays.stream(internalMailConfig.getTo())
                .filter(CharSequenceUtil::isNotBlank)
                .map(CharSequenceUtil::trim)
                .toList();
    }

    private List<String> getReceiversFromParam(SimpleUserInfo simpleUser) {
        try {
            SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(
                    MAIL_RECEIVERS_PARAM_KEY, simpleUser.getOrgId(), simpleUser.getTenantId());
            if (Objects.isNull(paramSetting)) {
                return Collections.emptyList();
            }
            return splitReceivers(paramSetting.getParamValue());
        } catch (Exception e) {
            log.warn("读取展会纠错邮件收件人配置失败，paramKey={}", MAIL_RECEIVERS_PARAM_KEY, e);
            return Collections.emptyList();
        }
    }

    private List<String> splitReceivers(String receiverConfig) {
        if (CharSequenceUtil.isBlank(receiverConfig)) {
            return Collections.emptyList();
        }
        return Arrays.stream(receiverConfig.split(","))
                .filter(CharSequenceUtil::isNotBlank)
                .map(CharSequenceUtil::trim)
                .toList();
    }

    /**
     * 将错误类型编码转换为邮件展示名称。
     *
     * @param errorTypes 错误类型JSON数组
     * @return 错误类型名称
     */
    private String buildErrorTypeNames(String errorTypes) {
        return JSON.parseArray(errorTypes, Integer.class).stream()
                .map(MarketingExhibitionCorrectionErrorTypeEnum::getByCode)
                .filter(Objects::nonNull)
                .map(MarketingExhibitionCorrectionErrorTypeEnum::getName)
                .collect(Collectors.joining("、"));
    }

    /**
     * 构建纠错邮件主题。
     *
     * @param exhibition 展会信息
     * @return 邮件主题
     */
    private String buildSubject(MarketingExhibition exhibition) {
        return "【展会信息纠错】" + exhibition.getName();
    }

    /**
     * 构建纠错邮件正文。
     *
     * @param exhibition 展会信息
     * @param correction 纠错记录
     * @param errorTypeNames 错误类型名称
     * @return 邮件正文
     */
    private String buildContent(MarketingExhibition exhibition,
                                MarketingExhibitionCorrection correction,
                                String errorTypeNames) {
        return String.join(System.lineSeparator(),
                "您好：",
                "",
                "收到一条展会信息纠错反馈，请协助核实并处理。",
                "",
                "展会名称：" + exhibition.getName(),
                "错误类型：" + errorTypeNames,
                "问题描述：" + correction.getErrorDescription(),
                "",
                "请根据以上反馈核实展会信息，并及时进行修正。");
    }
}
