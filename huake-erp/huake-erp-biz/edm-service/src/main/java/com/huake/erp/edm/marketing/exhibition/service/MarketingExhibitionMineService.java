package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionFavoriteMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionMapper;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionFavorite;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.enums.MarketingExhibitionSeasonEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMinePageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineRemoveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFunnelRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMinePageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineRemoveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPageRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 我的展会服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionMineService {

    @Resource
    private MarketingExhibitionMapper exhibitionMapper;

    @Resource
    private MarketingExhibitionService exhibitionService;

    @Resource
    private MarketingExhibitionSessionService sessionService;

    @Resource
    private MarketingExhibitionFavoriteMapper favoriteMapper;

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 当前用户我的展会分页。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public Page<MarketingExhibitionMinePageRespVo> page(MarketingExhibitionMinePageReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        fillMinePageContext(reqVo, simpleUser);
        Page<MarketingExhibitionPageRespVo> sourcePage = exhibitionMapper.findMinePage(
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        exhibitionService.fillPageRecords(sourcePage.getRecords(), simpleUser, true);
        Page<MarketingExhibitionMinePageRespVo> page = convertMinePage(sourcePage);
        fillLatestSessionFields(page.getRecords());
        return page;
    }

    /**
     * 查询当前用户我的展会国家/城市漏斗。
     *
     * @param reqVo 查询条件
     * @return 漏斗分页
     */
    public Page<MarketingExhibitionFunnelRespVo> locationFunnel(MarketingExhibitionMinePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingExhibitionMinePageReqVo queryReqVo = Objects.nonNull(reqVo)
                ? BeanUtil.copyProperties(reqVo, MarketingExhibitionMinePageReqVo.class)
                : new MarketingExhibitionMinePageReqVo();
        List<Long> selectedCityIds = normalizeOptionalIds(queryReqVo.getLocationCityIds());
        List<Long> funnelSortCityIds = normalizeFunnelSortIds(queryReqVo.getFunnelSorts());
        List<Long> priorityCityIds = CollUtil.isNotEmpty(funnelSortCityIds)
                ? funnelSortCityIds
                : selectedCityIds;
        fillMinePageContext(queryReqVo, simpleUser);
        // 漏斗只继承普通查询条件，避免任一漏斗值相互缩窄候选范围。
        queryReqVo.setCategoryOptionIds(null);
        queryReqVo.setFrequencyOptionIds(null);
        queryReqVo.setExhibitionStatuses(null);
        queryReqVo.setLocationCityIds(null);
        queryReqVo.setFunnelSorts(null);
        return exhibitionMapper.findMineLocationFunnel(new Page<>(queryReqVo.getPageNum(), queryReqVo.getPageSize()),
                queryReqVo, priorityCityIds);
    }

    /**
     * 将通用分页数据转换为我的展会独立返参。
     *
     * @param sourcePage 通用分页数据
     * @return 我的展会分页数据
     */
    private Page<MarketingExhibitionMinePageRespVo> convertMinePage(
            Page<MarketingExhibitionPageRespVo> sourcePage) {
        Page<MarketingExhibitionMinePageRespVo> resultPage = new Page<>(
                sourcePage.getCurrent(), sourcePage.getSize(), sourcePage.getTotal());
        resultPage.setRecords(sourcePage.getRecords().stream()
                .map(this::convertMineRecord)
                .toList());
        return resultPage;
    }

    /**
     * 将通用分页记录转换为我的展会记录，显式保留原始展会名称。
     *
     * @param sourceRecord 通用分页记录
     * @return 我的展会记录
     */
    private MarketingExhibitionMinePageRespVo convertMineRecord(MarketingExhibitionPageRespVo sourceRecord) {
        MarketingExhibitionMinePageRespVo targetRecord = BeanUtil.copyProperties(
                sourceRecord, MarketingExhibitionMinePageRespVo.class);
        targetRecord.setExhibitionName(sourceRecord.getExhibitionName());
        return targetRecord;
    }

    /**
     * 按最新届次批量回填届次展示字段和地点，避免分页记录逐条查询。
     *
     * @param records 我的展会分页记录
     */
    private void fillLatestSessionFields(List<MarketingExhibitionMinePageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(record -> record.setLatestSessionName(null));
        List<Long> latestSessionIds = records.stream()
                .map(MarketingExhibitionMinePageRespVo::getLatestSessionId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(latestSessionIds)) {
            return;
        }
        // 只查询分页展示需要的届次及地点字段，禁止使用部分字段实体执行更新。
        Map<Long, MarketingExhibitionSession> sessionMap = sessionService.list(
                        new LambdaQueryWrapper<MarketingExhibitionSession>()
                                .select(MarketingExhibitionSession::getId,
                                        MarketingExhibitionSession::getSessionName,
                                        MarketingExhibitionSession::getSessionNo,
                                        MarketingExhibitionSession::getYear,
                                        MarketingExhibitionSession::getSeason,
                                        MarketingExhibitionSession::getPeriodName,
                                        MarketingExhibitionSession::getCountryName,
                                        MarketingExhibitionSession::getProvinceName,
                                        MarketingExhibitionSession::getCityName)
                                .in(MarketingExhibitionSession::getId, latestSessionIds))
                .stream()
                .collect(Collectors.toMap(MarketingExhibitionSession::getId, Function.identity(), (first, second) -> first));
        records.forEach(record -> {
            MarketingExhibitionSession session = sessionMap.get(record.getLatestSessionId());
            if (Objects.nonNull(session)) {
                record.setLatestSessionName(session.getSessionName());
                record.setLatestSessionNo(session.getSessionNo());
                record.setLatestSessionYear(session.getYear());
                record.setLatestSessionSeasonName(getSeasonName(session.getSeason()));
                record.setLatestSessionPeriodName(session.getPeriodName());
                record.setCountryName(session.getCountryName());
                record.setProvinceName(session.getProvinceName());
                record.setCityName(session.getCityName());
            }
        });
    }

    /**
     * 获取最新届次季节的国际化名称。
     *
     * @param season 季节编码
     * @return 季节国际化名称
     */
    private String getSeasonName(Integer season) {
        MarketingExhibitionSeasonEnum seasonEnum = MarketingExhibitionSeasonEnum.getByCode(season);
        return Objects.isNull(seasonEnum)
                ? null
                : i18nConverter.convertConstant(seasonEnum.getI18nKey(), UserLocaleContextHolder.getLocale());
    }

    /**
     * 移出我的展会。
     *
     * @param reqVo 移出入参
     * @return 移出结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionMineRemoveRespVo remove(MarketingExhibitionMineRemoveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> exhibitionIds = normalizeIds(Objects.nonNull(reqVo) ? reqVo.getExhibitionIds() : null);
        requireExhibitionsExist(exhibitionIds);
        int removedCount = favoriteMapper.delete(new LambdaQueryWrapper<MarketingExhibitionFavorite>()
                .eq(MarketingExhibitionFavorite::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionFavorite::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionFavorite::getUserId, simpleUser.getUserId())
                .in(MarketingExhibitionFavorite::getExhibitionId, exhibitionIds));
        MarketingExhibitionMineRemoveRespVo respVo = new MarketingExhibitionMineRemoveRespVo();
        respVo.setRemovedCount(removedCount);
        return respVo;
    }

    /**
     * 批量校验待移出的展会均存在。
     *
     * @param exhibitionIds 展会 ID 集合
     */
    private void requireExhibitionsExist(List<Long> exhibitionIds) {
        long existsCount = exhibitionService.count(new LambdaQueryWrapper<MarketingExhibition>()
                .in(MarketingExhibition::getId, exhibitionIds));
        if (existsCount != exhibitionIds.size()) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NOT_EXISTS);
        }
    }

    private void fillMinePageContext(MarketingExhibitionMinePageReqVo reqVo, SimpleUserInfo simpleUser) {
        reqVo.setTenantId(simpleUser.getTenantId());
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        reqVo.setFavoriteFlag(Boolean.TRUE);
        reqVo.setSortSql(exhibitionService.buildSortSql(reqVo.getSorts()));
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        List<Long> normalized = normalizeOptionalIds(ids);
        if (CollUtil.isEmpty(normalized)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        return normalized;
    }

    /**
     * 规范化可选 ID 集合。
     *
     * @param ids 原始 ID 集合
     * @return 去重后的有效 ID 集合
     */
    private List<Long> normalizeOptionalIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
    }

    /**
     * 规范化漏斗优先排序城市 ID，保留前端传入顺序。
     *
     * @param funnelSorts 漏斗排序值
     * @return 有效城市 ID 集合
     */
    private List<Long> normalizeFunnelSortIds(List<String> funnelSorts) {
        if (CollUtil.isEmpty(funnelSorts)) {
            return Collections.emptyList();
        }
        List<Long> cityIds = new ArrayList<>();
        for (String funnelSort : funnelSorts) {
            if (CharSequenceUtil.isBlank(funnelSort)) {
                continue;
            }
            try {
                Long cityId = Long.valueOf(CharSequenceUtil.trim(funnelSort));
                if (JHLongUtil.isNotNullOrZero(cityId) && !cityIds.contains(cityId)) {
                    cityIds.add(cityId);
                }
            } catch (NumberFormatException ignored) {
                // 非法漏斗排序值不参与排序，避免影响正常候选查询。
            }
        }
        return cityIds;
    }

}
