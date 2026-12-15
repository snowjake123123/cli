package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionProviderRelMapper;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionProviderRel;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderDeleteRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderSaveRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 我的展会服务商服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionMineProviderService extends ServiceImpl<MarketingExhibitionProviderRelMapper, MarketingExhibitionProviderRel> {

    private static final long EXHIBITION_LEVEL_SESSION_ID = 0L;

    @Resource
    private MarketingExhibitionService exhibitionService;

    @Resource
    private MarketingExhibitionSessionService sessionService;

    /**
     * 查询当前组织维护的展会服务商。
     *
     * @param exhibitionId 展会 ID
     * @param sessionIds   届次 ID 集合
     * @param simpleUser   当前用户
     * @return 服务商列表
     */
    public List<MarketingExhibitionMineProviderRespVo> listProviders(Long exhibitionId,
                                                                     List<Long> sessionIds,
                                                                     SimpleUserInfo simpleUser) {
        List<Long> normalizedSessionIds = normalizeSessionIds(sessionIds);
        if (CollUtil.isEmpty(normalizedSessionIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listProviders(exhibitionId, normalizedSessionIds, simpleUser.getTenantId(), simpleUser.getOrgId());
    }

    /**
     * 查询我的展会服务商列表。
     *
     * @param reqVo 查询入参
     * @return 服务商列表
     */
    public List<MarketingExhibitionMineProviderRespVo> providerList(MarketingExhibitionMineDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        exhibitionService.requireExhibition(reqVo.getExhibitionId());
        // 不是我的展会时不抛异常，直接返回空集合。
        if (!exhibitionService.isFavorite(reqVo.getExhibitionId(), simpleUser)) {
            return Collections.emptyList();
        }
        // 未传届次时只查询展会维度服务商，传届次时复用保存逻辑校验届次归属。
        Long sessionId = resolveSessionId(reqVo.getExhibitionId(), reqVo.getSessionId());
        return listProviders(reqVo.getExhibitionId(), List.of(sessionId), simpleUser);
    }

    /**
     * 查询我的展会服务商详情。
     *
     * @param reqVo 详情入参
     * @return 服务商详情
     */
    public MarketingExhibitionMineProviderDetailRespVo providerDetail(MarketingExhibitionMineProviderDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getProviderRelId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 主键查询复用租户和逻辑删除拦截，查询成功后再校验组织及当前用户关注权限。
        MarketingExhibitionProviderRel providerRel = getById(reqVo.getProviderRelId());
        if (Objects.isNull(providerRel)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_REL_NOT_EXISTS);
        }
        exhibitionService.requireExhibition(providerRel.getExhibitionId());
        if (!Objects.equals(providerRel.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_DETAIL_NO_PERMISSION);
        }
        requireFavorite(providerRel.getExhibitionId(), simpleUser);
        return buildProviderDetailResp(providerRel);
    }

    /**
     * 保存我的展会服务商。
     *
     * @param reqVo 保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionMineProviderSaveRespVo saveProvider(MarketingExhibitionMineProviderSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validateSaveReq(reqVo);
        exhibitionService.requireExhibition(reqVo.getExhibitionId());
        requireFavorite(reqVo.getExhibitionId(), simpleUser);
        Long sessionId = resolveSessionId(reqVo.getExhibitionId(), reqVo.getSessionId());
        MarketingExhibitionProviderRel providerRel = buildProviderRel(reqVo, sessionId, simpleUser);
        if (JHLongUtil.isNotNullOrZero(reqVo.getProviderRelId())) {
            updateProvider(providerRel, reqVo.getProviderRelId(), simpleUser);
            providerRel.setId(reqVo.getProviderRelId());
        } else {
            insertOrRestoreProvider(providerRel, simpleUser);
        }
        MarketingExhibitionMineProviderSaveRespVo respVo = new MarketingExhibitionMineProviderSaveRespVo();
        respVo.setProviderRelId(providerRel.getId());
        return respVo;
    }

    /**
     * 删除我的展会服务商。
     *
     * @param reqVo 删除入参
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionMineProviderDeleteRespVo deleteProvider(MarketingExhibitionMineProviderDeleteReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> providerRelIds = normalizeIds(Objects.nonNull(reqVo) ? reqVo.getProviderRelIds() : null);
        long existsCount = count(new LambdaQueryWrapper<MarketingExhibitionProviderRel>()
                .eq(MarketingExhibitionProviderRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionProviderRel::getOrgId, simpleUser.getOrgId())
                .in(MarketingExhibitionProviderRel::getId, providerRelIds));
        if (existsCount != providerRelIds.size()) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_INVALID);
        }
        int deletedCount = baseMapper.delete(new LambdaQueryWrapper<MarketingExhibitionProviderRel>()
                .eq(MarketingExhibitionProviderRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionProviderRel::getOrgId, simpleUser.getOrgId())
                .in(MarketingExhibitionProviderRel::getId, providerRelIds));
        MarketingExhibitionMineProviderDeleteRespVo respVo = new MarketingExhibitionMineProviderDeleteRespVo();
        respVo.setDeletedCount(deletedCount);
        return respVo;
    }

    private void validateSaveReq(MarketingExhibitionMineProviderSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)
                || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())
                || !JHLongUtil.isNotNullOrZero(reqVo.getProviderId())
                || CharSequenceUtil.isBlank(reqVo.getProviderName())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_INVALID);
        }
        boolean currencyIdExists = JHLongUtil.isNotNullOrZero(reqVo.getCurrencyId());
        boolean currencyNameExists = CharSequenceUtil.isNotBlank(reqVo.getCurrencyName());
        if (currencyIdExists != currencyNameExists) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CURRENCY_INVALID);
        }
    }

    private Long resolveSessionId(Long exhibitionId, Long requestSessionId) {
        if (!JHLongUtil.isNotNullOrZero(requestSessionId)) {
            return EXHIBITION_LEVEL_SESSION_ID;
        }
        MarketingExhibitionSession session = sessionService.getOne(new LambdaQueryWrapper<MarketingExhibitionSession>()
                .eq(MarketingExhibitionSession::getId, requestSessionId)
                .eq(MarketingExhibitionSession::getExhibitionId, exhibitionId), false);
        if (Objects.isNull(session)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        return requestSessionId;
    }

    private void requireFavorite(Long exhibitionId, SimpleUserInfo simpleUser) {
        if (!exhibitionService.isFavorite(exhibitionId, simpleUser)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_MINE_NOT_FAVORITED);
        }
    }

    /**
     * 组装我的展会服务商详情返参。
     *
     * @param providerRel 服务商维护记录
     * @return 服务商详情
     */
    private MarketingExhibitionMineProviderDetailRespVo buildProviderDetailResp(MarketingExhibitionProviderRel providerRel) {
        MarketingExhibitionMineProviderDetailRespVo respVo = new MarketingExhibitionMineProviderDetailRespVo();
        respVo.setProviderRelId(providerRel.getId());
        respVo.setExhibitionId(providerRel.getExhibitionId());
        respVo.setSessionId(providerRel.getExhibitionSessionId());
        respVo.setProviderId(providerRel.getProviderId());
        respVo.setProviderCode(providerRel.getProviderCode());
        respVo.setProviderName(providerRel.getProviderName());
        respVo.setContactId(providerRel.getContactId());
        respVo.setContactName(providerRel.getContactName());
        respVo.setContactPhone(providerRel.getContactPhone());
        respVo.setContactEmail(providerRel.getContactEmail());
        respVo.setServiceContent(providerRel.getServiceContent());
        respVo.setQuoteAmount(providerRel.getQuoteAmount());
        respVo.setCurrencyId(providerRel.getCurrencyId());
        respVo.setCurrencyName(providerRel.getCurrencyName());
        return respVo;
    }

    private MarketingExhibitionProviderRel buildProviderRel(MarketingExhibitionMineProviderSaveReqVo reqVo,
                                                            Long sessionId,
                                                            SimpleUserInfo simpleUser) {
        MarketingExhibitionProviderRel providerRel = new MarketingExhibitionProviderRel();
        providerRel.setId(IdWorker.getId());
        providerRel.setExhibitionId(reqVo.getExhibitionId());
        providerRel.setExhibitionSessionId(sessionId);
        providerRel.setProviderId(reqVo.getProviderId());
        providerRel.setProviderCode(CharSequenceUtil.trim(reqVo.getProviderCode()));
        providerRel.setProviderName(CharSequenceUtil.trim(reqVo.getProviderName()));
        providerRel.setContactId(reqVo.getContactId());
        providerRel.setContactName(CharSequenceUtil.trim(reqVo.getContactName()));
        providerRel.setContactPhone(CharSequenceUtil.trim(reqVo.getContactPhone()));
        providerRel.setContactEmail(CharSequenceUtil.trim(reqVo.getContactEmail()));
        providerRel.setServiceContent(reqVo.getServiceContent());
        providerRel.setQuoteAmount(reqVo.getQuoteAmount());
        providerRel.setCurrencyId(reqVo.getCurrencyId());
        providerRel.setCurrencyName(CharSequenceUtil.trim(reqVo.getCurrencyName()));
        providerRel.setOrgId(simpleUser.getOrgId());
        return providerRel;
    }

    private void updateProvider(MarketingExhibitionProviderRel providerRel, Long providerRelId, SimpleUserInfo simpleUser) {
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<MarketingExhibitionProviderRel>()
                .set(MarketingExhibitionProviderRel::getExhibitionId, providerRel.getExhibitionId())
                .set(MarketingExhibitionProviderRel::getExhibitionSessionId, providerRel.getExhibitionSessionId())
                .set(MarketingExhibitionProviderRel::getProviderId, providerRel.getProviderId())
                .set(MarketingExhibitionProviderRel::getProviderCode, providerRel.getProviderCode())
                .set(MarketingExhibitionProviderRel::getProviderName, providerRel.getProviderName())
                .set(MarketingExhibitionProviderRel::getContactId, providerRel.getContactId())
                .set(MarketingExhibitionProviderRel::getContactName, providerRel.getContactName())
                .set(MarketingExhibitionProviderRel::getContactPhone, providerRel.getContactPhone())
                .set(MarketingExhibitionProviderRel::getContactEmail, providerRel.getContactEmail())
                .set(MarketingExhibitionProviderRel::getServiceContent, providerRel.getServiceContent())
                .set(MarketingExhibitionProviderRel::getQuoteAmount, providerRel.getQuoteAmount())
                .set(MarketingExhibitionProviderRel::getCurrencyId, providerRel.getCurrencyId())
                .set(MarketingExhibitionProviderRel::getCurrencyName, providerRel.getCurrencyName())
                .eq(MarketingExhibitionProviderRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionProviderRel::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionProviderRel::getId, providerRelId));
        if (updated <= 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_INVALID);
        }
    }

    private void insertOrRestoreProvider(MarketingExhibitionProviderRel providerRel, SimpleUserInfo simpleUser) {
        MarketingExhibitionProviderRel existed = getOne(new LambdaQueryWrapper<MarketingExhibitionProviderRel>()
                .eq(MarketingExhibitionProviderRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionProviderRel::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionProviderRel::getExhibitionId, providerRel.getExhibitionId())
                .eq(MarketingExhibitionProviderRel::getExhibitionSessionId, providerRel.getExhibitionSessionId())
                .eq(MarketingExhibitionProviderRel::getProviderId, providerRel.getProviderId()), false);
        if (Objects.nonNull(existed)) {
            // 同一维度重复保存时按编辑处理，刷新前端提交的服务商快照和维护信息。
            updateProvider(providerRel, existed.getId(), simpleUser);
            providerRel.setId(existed.getId());
            return;
        }
        int restored = baseMapper.restoreProvider(providerRel, simpleUser.getTenantId(), simpleUser.getOrgId());
        if (restored > 0) {
            MarketingExhibitionProviderRel restoredProvider = getOne(new LambdaQueryWrapper<MarketingExhibitionProviderRel>()
                    .eq(MarketingExhibitionProviderRel::getTenantId, simpleUser.getTenantId())
                    .eq(MarketingExhibitionProviderRel::getOrgId, simpleUser.getOrgId())
                    .eq(MarketingExhibitionProviderRel::getExhibitionId, providerRel.getExhibitionId())
                    .eq(MarketingExhibitionProviderRel::getExhibitionSessionId, providerRel.getExhibitionSessionId())
                    .eq(MarketingExhibitionProviderRel::getProviderId, providerRel.getProviderId()), false);
            if (Objects.nonNull(restoredProvider)) {
                providerRel.setId(restoredProvider.getId());
            }
            return;
        }
        baseMapper.insert(providerRel);
    }

    private List<Long> normalizeIds(List<Long> ids) {
        List<Long> normalized = normalizeOptionalIds(ids);
        if (CollUtil.isEmpty(normalized)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PROVIDER_INVALID);
        }
        return normalized;
    }

    private List<Long> normalizeSessionIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .filter(item -> Objects.equals(item, EXHIBITION_LEVEL_SESSION_ID) || JHLongUtil.isNotNullOrZero(item))
                .distinct()
                .toList();
    }

    private List<Long> normalizeOptionalIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
    }
}
