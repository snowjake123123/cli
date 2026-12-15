package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionSessionMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionSessionPartnerMapper;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSessionPartner;
import com.huake.erp.model.edm.enums.MarketingExhibitionOptionTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionPartnerTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionSourceTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionStatusEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionPartnerReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionPartnerRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionSaveRespVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaDetailVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysGeographicalAreaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 展会届次服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionSessionService extends ServiceImpl<MarketingExhibitionSessionMapper, MarketingExhibitionSession> {

    @Resource
    private MarketingExhibitionOptionService optionService;

    @Resource
    private MarketingExhibitionMapper exhibitionMapper;

    @Resource
    private MarketingExhibitionSessionPartnerMapper sessionPartnerMapper;

    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;

    /**
     * 保存展会届次和合作方。
     *
     * @param reqVo 保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionSessionSaveRespVo saveSession(MarketingExhibitionSessionSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingExhibition exhibition = requireExhibition(reqVo);
        MarketingExhibitionSession session = saveSessionOnly(reqVo, exhibition.getId(), simpleUser);
        syncPartners(session.getId(), reqVo, simpleUser);
        refreshExhibitionStatus(exhibition.getId());
        MarketingExhibitionSessionSaveRespVo respVo = new MarketingExhibitionSessionSaveRespVo();
        respVo.setSessionId(session.getId());
        respVo.setExhibitionId(exhibition.getId());
        respVo.setVersion(session.getVersion());
        respVo.setExhibitionVersion(getExhibitionVersion(exhibition.getId()));
        return respVo;
    }

    /**
     * 查询展会届次列表。
     *
     * @param reqVo 查询入参
     * @return 届次列表
     */
    public List<MarketingExhibitionSessionListRespVo> listSessions(MarketingExhibitionSessionListReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        requireExhibition(reqVo.getExhibitionId());
        List<MarketingExhibitionSessionListRespVo> sessions = baseMapper.listByExhibitionId(reqVo.getExhibitionId());
        if (CollUtil.isEmpty(sessions)) {
            return Collections.emptyList();
        }
        Long defaultSessionId = sessions.get(0).getSessionId();
        sessions.forEach(item -> item.setDefaultFlag(Objects.equals(item.getSessionId(), defaultSessionId)));
        return sessions;
    }

    /**
     * 查询届次详情。
     *
     * @param reqVo 详情入参
     * @return 届次详情
     */
    public MarketingExhibitionSessionDetailRespVo detail(MarketingExhibitionSessionDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSessionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_EMPTY);
        }
        MarketingExhibitionSessionDetailRespVo detail = detailIfExists(reqVo.getSessionId());
        if (Objects.isNull(detail)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        return detail;
    }

    /**
     * 删除届次前校验参展计划引用。
     *
     * @param reqVo 删除校验入参
     * @return true：允许删除
     */
    public Boolean deleteCheck(MarketingExhibitionSessionDeleteCheckReqVo reqVo) {
        Long exhibitionId = Objects.nonNull(reqVo) ? reqVo.getExhibitionId() : null;
        Long sessionId = Objects.nonNull(reqVo) ? reqVo.getSessionId() : null;
        requireSession(exhibitionId, sessionId);
        validateSessionCanDelete(reqVo.getExhibitionId(), List.of(reqVo.getSessionId()));
        return Boolean.TRUE;
    }

    /**
     * 删除展会届次。
     *
     * @param reqVo 删除入参
     * @return true：删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteSession(MarketingExhibitionSessionDeleteReqVo reqVo) {
        Long exhibitionId = Objects.nonNull(reqVo) ? reqVo.getExhibitionId() : null;
        Long sessionId = Objects.nonNull(reqVo) ? reqVo.getSessionId() : null;
        MarketingExhibitionSession session = requireSession(exhibitionId, sessionId);
        validateSessionCanDelete(exhibitionId, List.of(sessionId));

        // 届次与合作方统一逻辑删除，避免遗留不可见的孤立关联数据。
        sessionPartnerMapper.delete(new LambdaQueryWrapper<MarketingExhibitionSessionPartner>()
                .eq(MarketingExhibitionSessionPartner::getExhibitionSessionId, sessionId));
        if (!removeById(session.getId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        refreshExhibitionStatus(exhibitionId);
        return Boolean.TRUE;
    }

    /**
     * 查询届次详情，数据不存在时返回空，供展会详情做选中届次兜底。
     *
     * @param sessionId 届次 ID
     * @return 届次详情
     */
    public MarketingExhibitionSessionDetailRespVo detailIfExists(Long sessionId) {
        if (!JHLongUtil.isNotNullOrZero(sessionId)) {
            return null;
        }
        MarketingExhibitionSessionDetailRespVo detail = baseMapper.detail(sessionId);
        if (Objects.nonNull(detail)) {
            fillPartners(detail);
        }
        return detail;
    }

    /**
     * 保存届次主体，不处理合作方。
     *
     * @param reqVo        保存入参
     * @param exhibitionId 展会 ID
     * @param simpleUser   当前用户
     * @return 届次实体
     */
    public MarketingExhibitionSession saveSessionOnly(MarketingExhibitionSessionSaveReqVo reqVo, Long exhibitionId, SimpleUserInfo simpleUser) {
        validateSessionReq(reqVo, exhibitionId);
        fillAndValidateLocation(reqVo);
        fillPeriod(reqVo, simpleUser);
        boolean insert = !JHLongUtil.isNotNullOrZero(reqVo.getSessionId());
        MarketingExhibitionSession session = BeanUtil.copyProperties(reqVo, MarketingExhibitionSession.class);
        session.setId(reqVo.getSessionId());
        session.setExhibitionId(exhibitionId);
        session.setSourceType(Objects.nonNull(reqVo.getSourceType()) ? reqVo.getSourceType() : MarketingExhibitionSourceTypeEnum.USER.getCode());
        session.setOrgId(simpleUser.getOrgId());
        session.setVersion(insert ? 0 : reqVo.getVersion());
        if (insert) {
            session.setId(IdWorker.getId());
            save(session);
            return session;
        }
        if (Objects.isNull(reqVo.getVersion())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_VERSION_EMPTY);
        }
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<MarketingExhibitionSession>()
                .set(MarketingExhibitionSession::getSessionNo, session.getSessionNo())
                .set(MarketingExhibitionSession::getYear, session.getYear())
                .set(MarketingExhibitionSession::getSeason, session.getSeason())
                .set(MarketingExhibitionSession::getPeriodOptionId, session.getPeriodOptionId())
                .set(MarketingExhibitionSession::getPeriodName, session.getPeriodName())
                .set(MarketingExhibitionSession::getSessionName, session.getSessionName())
                .set(MarketingExhibitionSession::getStartTime, session.getStartTime())
                .set(MarketingExhibitionSession::getEndTime, session.getEndTime())
                .set(MarketingExhibitionSession::getCountryId, session.getCountryId())
                .set(MarketingExhibitionSession::getCountryName, session.getCountryName())
                .set(MarketingExhibitionSession::getCountryNameEn, session.getCountryNameEn())
                .set(MarketingExhibitionSession::getProvinceId, session.getProvinceId())
                .set(MarketingExhibitionSession::getProvinceName, session.getProvinceName())
                .set(MarketingExhibitionSession::getProvinceNameEn, session.getProvinceNameEn())
                .set(MarketingExhibitionSession::getCityId, session.getCityId())
                .set(MarketingExhibitionSession::getCityName, session.getCityName())
                .set(MarketingExhibitionSession::getCityNameEn, session.getCityNameEn())
                .set(MarketingExhibitionSession::getVenue, session.getVenue())
                .set(MarketingExhibitionSession::getAddress, session.getAddress())
                .set(MarketingExhibitionSession::getSourceType, session.getSourceType())
                .setSql("version = version + 1")
                .eq(MarketingExhibitionSession::getId, session.getId())
                .eq(MarketingExhibitionSession::getExhibitionId, exhibitionId)
                .eq(MarketingExhibitionSession::getVersion, reqVo.getVersion()));
        if (updated <= 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_VERSION_CONFLICT);
        }
        session.setVersion(reqVo.getVersion() + 1);
        return session;
    }

    /**
     * 同步届次合作方。
     *
     * @param sessionId  届次 ID
     * @param reqVo      届次保存入参
     * @param simpleUser 当前用户
     */
    public void syncPartners(Long sessionId, MarketingExhibitionSessionSaveReqVo reqVo, SimpleUserInfo simpleUser) {
        sessionPartnerMapper.delete(new LambdaQueryWrapper<MarketingExhibitionSessionPartner>()
                .eq(MarketingExhibitionSessionPartner::getExhibitionSessionId, sessionId));
        List<MarketingExhibitionSessionPartner> partners = CollUtil.newArrayList();
        appendPartners(partners, sessionId, reqVo.getOrganizers(), MarketingExhibitionPartnerTypeEnum.ORGANIZER, simpleUser);
        appendPartners(partners, sessionId, reqVo.getUndertakers(), MarketingExhibitionPartnerTypeEnum.UNDERTAKER, simpleUser);
        if (CollUtil.isNotEmpty(partners)) {
            sessionPartnerMapper.insertBatchSomeColumn(partners);
        }
    }

    /**
     * 刷新展会状态缓存。
     *
     * @param exhibitionId 展会 ID
     */
    public void refreshExhibitionStatus(Long exhibitionId) {
        MarketingExhibitionSession latestSession = getLatestSession(exhibitionId);
        MarketingExhibitionStatusEnum statusEnum = resolveStatus(latestSession, new Date());
        exhibitionMapper.update(null, new LambdaUpdateWrapper<MarketingExhibition>()
                .set(MarketingExhibition::getExhibitionStatus, statusEnum.getCode())
                .set(MarketingExhibition::getStatusRefreshTime, new Date())
                .setSql("version = IFNULL(version, 0) + 1")
                .eq(MarketingExhibition::getId, exhibitionId));
    }

    /**
     * 查询指定展会最新届次。
     *
     * @param exhibitionId 展会 ID
     * @return 最新届次
     */
    public MarketingExhibitionSession getLatestSession(Long exhibitionId) {
        // 最新届次按开始时间优先，创建时间和 ID 稳定兜底。
        return getOne(new LambdaQueryWrapper<MarketingExhibitionSession>()
                .eq(MarketingExhibitionSession::getExhibitionId, exhibitionId)
                .orderByDesc(MarketingExhibitionSession::getStartTime)
                .orderByDesc(MarketingExhibitionSession::getCreateTime)
                .orderByDesc(MarketingExhibitionSession::getId)
                .last("LIMIT 1"), false);
    }

    /**
     * 删除届次前校验计划引用。
     *
     * @param exhibitionId 展会 ID
     * @param sessionIds   届次 ID 集合
     */
    public void validateSessionCanDelete(Long exhibitionId, List<Long> sessionIds) {
        if (CollUtil.isEmpty(sessionIds)) {
            return;
        }
        // 届次是公共资料，删除校验要看全租户计划引用，避免误删其它组织已使用的公共届次。
        long relatedCount = Objects.requireNonNullElse(baseMapper.countPlanReferenceBySessionIds(exhibitionId, sessionIds), 0L);
        if (relatedCount > 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_PLAN_RELATED_NOT_DELETE);
        }
    }

    private MarketingExhibition requireExhibition(MarketingExhibitionSessionSaveReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        return requireExhibition(reqVo.getExhibitionId());
    }

    private MarketingExhibition requireExhibition(Long exhibitionId) {
        MarketingExhibition exhibition = exhibitionMapper.selectById(exhibitionId);
        if (Objects.isNull(exhibition)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NOT_EXISTS);
        }
        return exhibition;
    }

    /**
     * 校验并获取指定展会下的届次。
     *
     * @param exhibitionId 展会 ID
     * @param sessionId    届次 ID
     * @return 届次实体
     */
    private MarketingExhibitionSession requireSession(Long exhibitionId, Long sessionId) {
        if (!JHLongUtil.isNotNullOrZero(exhibitionId)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        if (!JHLongUtil.isNotNullOrZero(sessionId)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_EMPTY);
        }
        requireExhibition(exhibitionId);
        MarketingExhibitionSession session = getOne(new LambdaQueryWrapper<MarketingExhibitionSession>()
                .eq(MarketingExhibitionSession::getId, sessionId)
                .eq(MarketingExhibitionSession::getExhibitionId, exhibitionId), false);
        if (Objects.isNull(session)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        return session;
    }

    private void validateSessionReq(MarketingExhibitionSessionSaveReqVo reqVo, Long exhibitionId) {
        if (!JHLongUtil.isNotNullOrZero(exhibitionId)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        if (Objects.isNull(reqVo)
                || Objects.isNull(reqVo.getYear())
                || CharSequenceUtil.isBlank(reqVo.getSessionName())
                || Objects.isNull(reqVo.getStartTime())
                || Objects.isNull(reqVo.getEndTime())
                || !JHLongUtil.isNotNullOrZero(reqVo.getCountryId())
                || !JHLongUtil.isNotNullOrZero(reqVo.getCityId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        if (reqVo.getStartTime().after(reqVo.getEndTime())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_TIME_INVALID);
        }
        if (JHLongUtil.isNotNullOrZero(reqVo.getSessionId())) {
            MarketingExhibitionSession old = getById(reqVo.getSessionId());
            if (Objects.isNull(old) || !Objects.equals(old.getExhibitionId(), exhibitionId)) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
            }
        }
    }

    /**
     * 校验届次国家、省份、城市来源于系统行政区划，并回填中文标准名称；英文名由前端提交并随届次保存。
     *
     * @param reqVo 届次保存入参
     */
    private void fillAndValidateLocation(MarketingExhibitionSessionSaveReqVo reqVo) {
        SysGeographicalAreaDetailVo city = sysGeographicalAreaService.getBaseMapper().areaDetail(reqVo.getCityId());
        if (Objects.isNull(city)
                || !Objects.equals(city.getCountryId(), reqVo.getCountryId())
                || !JHLongUtil.isNotNullOrZero(city.getStateId())
                || CharSequenceUtil.isBlank(city.getCountry())
                || CharSequenceUtil.isBlank(city.getState())
                || CharSequenceUtil.isBlank(city.getCName())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_LOCATION_INVALID);
        }
        // 省份未传时按城市父级自动补齐；传值时必须与城市所属省份一致。
        if (JHLongUtil.isNotNullOrZero(reqVo.getProvinceId())
                && !Objects.equals(reqVo.getProvinceId(), city.getStateId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_LOCATION_INVALID);
        }
        reqVo.setCountryName(city.getCountry());
        reqVo.setCountryNameEn(CharSequenceUtil.trim(reqVo.getCountryNameEn()));
        reqVo.setProvinceId(city.getStateId());
        reqVo.setProvinceName(city.getState());
        reqVo.setProvinceNameEn(CharSequenceUtil.trim(reqVo.getProvinceNameEn()));
        reqVo.setCityName(city.getCName());
        reqVo.setCityNameEn(CharSequenceUtil.trim(reqVo.getCityNameEn()));
    }

    private void fillPeriod(MarketingExhibitionSessionSaveReqVo reqVo, SimpleUserInfo simpleUser) {
        if (JHLongUtil.isNotNullOrZero(reqVo.getPeriodOptionId())) {
            MarketingExhibitionOption option = optionService.requireOption(reqVo.getPeriodOptionId(), MarketingExhibitionOptionTypeEnum.PERIOD);
            reqVo.setPeriodName(option.getOptionName());
            return;
        }
        MarketingExhibitionOption option = optionService.createOrReusePeriod(reqVo.getPeriodName(), simpleUser.getOrgId());
        if (Objects.nonNull(option)) {
            reqVo.setPeriodOptionId(option.getId());
            reqVo.setPeriodName(option.getOptionName());
        }
    }

    private void appendPartners(List<MarketingExhibitionSessionPartner> target,
                                Long sessionId,
                                List<MarketingExhibitionSessionPartnerReqVo> partners,
                                MarketingExhibitionPartnerTypeEnum partnerType,
                                SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(partners)) {
            return;
        }
        for (MarketingExhibitionSessionPartnerReqVo partnerReqVo : partners) {
            if (Objects.isNull(partnerReqVo) || CharSequenceUtil.isBlank(partnerReqVo.getPartnerName())) {
                continue;
            }
            MarketingExhibitionSessionPartner partner = BeanUtil.copyProperties(partnerReqVo, MarketingExhibitionSessionPartner.class);
            partner.setId(IdWorker.getId());
            partner.setExhibitionSessionId(sessionId);
            partner.setPartnerType(partnerType.getCode());
            partner.setOrgId(simpleUser.getOrgId());
            target.add(partner);
        }
    }

    private void fillPartners(MarketingExhibitionSessionDetailRespVo detail) {
        List<MarketingExhibitionSessionPartnerRespVo> partners = sessionPartnerMapper.listBySessionId(detail.getSessionId());
        detail.setOrganizers(partners.stream()
                .filter(item -> Objects.equals(item.getPartnerType(), MarketingExhibitionPartnerTypeEnum.ORGANIZER.getCode()))
                .toList());
        detail.setUndertakers(partners.stream()
                .filter(item -> Objects.equals(item.getPartnerType(), MarketingExhibitionPartnerTypeEnum.UNDERTAKER.getCode()))
                .toList());
    }

    private Integer getExhibitionVersion(Long exhibitionId) {
        MarketingExhibition exhibition = exhibitionMapper.selectById(exhibitionId);
        return Objects.nonNull(exhibition) ? exhibition.getVersion() : null;
    }

    private MarketingExhibitionStatusEnum resolveStatus(MarketingExhibitionSession latestSession, Date now) {
        if (Objects.isNull(latestSession)
                || Objects.isNull(latestSession.getStartTime())
                || Objects.isNull(latestSession.getEndTime())) {
            return MarketingExhibitionStatusEnum.PENDING;
        }
        if (now.before(latestSession.getStartTime())) {
            return MarketingExhibitionStatusEnum.NOT_STARTED;
        }
        if (!now.after(latestSession.getEndTime())) {
            return MarketingExhibitionStatusEnum.ONGOING;
        }
        return MarketingExhibitionStatusEnum.ENDED;
    }
}
