package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionFavoriteMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionOptionRelMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionSessionMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionSessionPartnerMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionTagRelMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionTagMapper;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionFavorite;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOptionRel;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSessionPartner;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionTagRel;
import com.huake.erp.model.edm.enums.MarketingExhibitionOptionTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionSourceTypeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionStatusEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionTagScopeEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionLatestSessionDto;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionOptionRelDto;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionFavoriteSwitchReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMaintainSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMaintainSessionReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSelectPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDeleteCheckItemRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDeleteCheckRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDeleteRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFavoriteSwitchRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFunnelRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMaintainSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionOptionRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSelectRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 展会目录服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionService extends ServiceImpl<MarketingExhibitionMapper, MarketingExhibition> {

    private static final String DEFAULT_SORT_SQL = "me.update_time DESC, me.id DESC";

    private static final Map<String, String> SORT_FIELD_MAP = Map.of(
            "exhibitionName", "me.name",
            "sourceType", "me.source_type",
            "exhibitionStatus", "me.exhibition_status",
            "updateTime", "me.update_time"
    );

    @Resource
    private MarketingExhibitionOptionService optionService;

    @Resource
    @Lazy
    private MarketingExhibitionSessionService sessionService;

    @Resource
    private MarketingExhibitionOptionRelMapper optionRelMapper;

    @Resource
    private MarketingExhibitionSessionMapper sessionMapper;

    @Resource
    private MarketingExhibitionTagMapper tagMapper;

    @Resource
    private MarketingExhibitionFavoriteMapper favoriteMapper;

    @Resource
    private MarketingExhibitionTagRelMapper tagRelMapper;

    @Resource
    private MarketingExhibitionSessionPartnerMapper sessionPartnerMapper;

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 展会目录分页。
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public Page<MarketingExhibitionPageRespVo> page(MarketingExhibitionPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        fillPageContext(reqVo, simpleUser);
        Page<MarketingExhibitionPageRespVo> page = baseMapper.findPage(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        fillPageRecords(page.getRecords(), simpleUser, false);
        return page;
    }

    /**
     * 查询展会下拉分页。
     *
     * @param reqVo 查询条件
     * @return 展会下拉分页
     */
    public Page<MarketingExhibitionSelectRespVo> selectPage(MarketingExhibitionSelectPageReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        return baseMapper.findSelectPage(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
    }

    /**
     * 展会类别漏斗。
     *
     * @param reqVo 查询条件
     * @return 漏斗分页
     */
    public Page<MarketingExhibitionFunnelRespVo> categoryFunnel(MarketingExhibitionPageReqVo reqVo) {
        return optionFunnel(reqVo, MarketingExhibitionOptionTypeEnum.CATEGORY);
    }

    /**
     * 频次漏斗。
     *
     * @param reqVo 查询条件
     * @return 漏斗分页
     */
    public Page<MarketingExhibitionFunnelRespVo> frequencyFunnel(MarketingExhibitionPageReqVo reqVo) {
        return optionFunnel(reqVo, MarketingExhibitionOptionTypeEnum.FREQUENCY);
    }

    /**
     * 保存展会基础信息。
     *
     * @param reqVo 保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionSaveRespVo saveExhibition(MarketingExhibitionSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validateSave(reqVo);
        List<MarketingExhibitionOption> categories = reqVo.getCategoryOptionIds().stream()
                .map(id -> optionService.requireOption(id, MarketingExhibitionOptionTypeEnum.CATEGORY))
                .toList();
        MarketingExhibitionOption frequency = optionService.requireOption(reqVo.getFrequencyOptionId(), MarketingExhibitionOptionTypeEnum.FREQUENCY);
        boolean insert = !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId());
        checkDuplicateName(reqVo, insert);

        MarketingExhibition exhibition = insert ? buildInsertEntity(reqVo, simpleUser) : updateExhibition(reqVo);
        syncOptionRelations(exhibition.getId(), categories, frequency, simpleUser.getOrgId());

        MarketingExhibition saved = getById(exhibition.getId());
        MarketingExhibitionSaveRespVo respVo = new MarketingExhibitionSaveRespVo();
        respVo.setExhibitionId(exhibition.getId());
        respVo.setVersion(Objects.nonNull(saved) ? saved.getVersion() : exhibition.getVersion());
        respVo.setDuplicateFlag(Boolean.FALSE);
        return respVo;
    }

    /**
     * 查询展会详情。
     *
     * @param reqVo 详情入参
     * @return 展会详情
     */
    public MarketingExhibitionDetailRespVo detail(MarketingExhibitionDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingExhibition exhibition = requireExhibition(reqVo.getExhibitionId());
        MarketingExhibitionDetailRespVo respVo = BeanUtil.copyProperties(exhibition, MarketingExhibitionDetailRespVo.class);
        respVo.setExhibitionId(exhibition.getId());
        respVo.setExhibitionName(exhibition.getName());
        respVo.setFavoriteFlag(isFavorite(exhibition.getId(), simpleUser));
        respVo.setSourceTypeName(getSourceTypeName(exhibition.getSourceType()));
        fillDetailOptionsAndTags(respVo, simpleUser);
        MarketingExhibitionSessionDetailRespVo selectedSession = resolveSelectedSession(exhibition, reqVo.getSessionId());
        respVo.setSelectedSession(selectedSession);
        Integer exhibitionStatus = resolveExhibitionStatus(exhibition);
        respVo.setExhibitionStatus(exhibitionStatus);
        respVo.setExhibitionStatusName(getStatusName(exhibitionStatus));
        return respVo;
    }

    /**
     * 删除前检查。
     *
     * @param reqVo 检查入参
     * @return 检查结果
     */
    public MarketingExhibitionDeleteCheckRespVo deleteCheck(MarketingExhibitionDeleteCheckReqVo reqVo) {
        List<Long> exhibitionIds = normalizeIds(Objects.nonNull(reqVo) ? reqVo.getExhibitionIds() : null);
        List<MarketingExhibitionDeleteCheckItemRespVo> items = buildDeleteCheckItems(exhibitionIds);
        MarketingExhibitionDeleteCheckRespVo respVo = new MarketingExhibitionDeleteCheckRespVo();
        respVo.setItems(items);
        respVo.setAllowDelete(items.stream().allMatch(MarketingExhibitionDeleteCheckItemRespVo::getAllowDelete));
        return respVo;
    }

    /**
     * 删除展会公共资料。
     *
     * @param reqVo 删除入参
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionDeleteRespVo delete(MarketingExhibitionDeleteReqVo reqVo) {
        List<Long> exhibitionIds = normalizeIds(Objects.nonNull(reqVo) ? reqVo.getExhibitionIds() : null);
        List<MarketingExhibitionDeleteCheckItemRespVo> failedItems = buildDeleteCheckItems(exhibitionIds).stream()
                .filter(item -> Boolean.FALSE.equals(item.getAllowDelete()))
                .toList();
        if (CollUtil.isNotEmpty(failedItems)) {
            throw new ServiceException(resolveFirstDeleteError(failedItems));
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> sessionIds = sessionService.list(new LambdaQueryWrapper<MarketingExhibitionSession>()
                        .select(MarketingExhibitionSession::getId)
                        .in(MarketingExhibitionSession::getExhibitionId, exhibitionIds))
                .stream()
                .map(MarketingExhibitionSession::getId)
                .toList();
        removeByIds(exhibitionIds);
        if (CollUtil.isNotEmpty(sessionIds)) {
            sessionPartnerMapper.delete(new LambdaQueryWrapper<MarketingExhibitionSessionPartner>()
                    .in(MarketingExhibitionSessionPartner::getExhibitionSessionId, sessionIds));
            sessionService.removeByIds(sessionIds);
        }
        optionRelMapper.delete(new LambdaQueryWrapper<MarketingExhibitionOptionRel>()
                .in(MarketingExhibitionOptionRel::getExhibitionId, exhibitionIds));
        tagRelMapper.delete(new LambdaQueryWrapper<MarketingExhibitionTagRel>()
                .in(MarketingExhibitionTagRel::getExhibitionId, exhibitionIds)
                .eq(MarketingExhibitionTagRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTagRel::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTagRel::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode()));

        MarketingExhibitionDeleteRespVo respVo = new MarketingExhibitionDeleteRespVo();
        respVo.setSuccessFlag(Boolean.TRUE);
        respVo.setDeletedCount(exhibitionIds.size());
        respVo.setFailedItems(Collections.emptyList());
        return respVo;
    }

    /**
     * 星标或取消星标。
     *
     * @param reqVo 星标入参
     * @return 星标结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionFavoriteSwitchRespVo favoriteSwitch(MarketingExhibitionFavoriteSwitchReqVo reqVo) {
        if (Objects.isNull(reqVo)
                || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())
                || Objects.isNull(reqVo.getFavoriteFlag())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        requireExhibition(reqVo.getExhibitionId());
        Date favoriteTime = new Date();
        if (Boolean.TRUE.equals(reqVo.getFavoriteFlag())) {
            upsertFavorite(reqVo.getExhibitionId(), simpleUser, favoriteTime);
        } else {
            favoriteMapper.delete(new LambdaQueryWrapper<MarketingExhibitionFavorite>()
                    .eq(MarketingExhibitionFavorite::getTenantId, simpleUser.getTenantId())
                    .eq(MarketingExhibitionFavorite::getOrgId, simpleUser.getOrgId())
                    .eq(MarketingExhibitionFavorite::getUserId, simpleUser.getUserId())
                    .eq(MarketingExhibitionFavorite::getExhibitionId, reqVo.getExhibitionId()));
            favoriteTime = null;
        }
        MarketingExhibitionFavoriteSwitchRespVo respVo = new MarketingExhibitionFavoriteSwitchRespVo();
        respVo.setExhibitionId(reqVo.getExhibitionId());
        respVo.setFavoriteFlag(reqVo.getFavoriteFlag());
        respVo.setFavoriteTime(favoriteTime);
        return respVo;
    }

    /**
     * 管理弹窗一次性保存展会和届次。
     *
     * @param reqVo 维护保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionMaintainSaveRespVo maintainSave(MarketingExhibitionMaintainSaveReqVo reqVo) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getExhibition())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingExhibitionSaveRespVo exhibitionResp = saveExhibition(reqVo.getExhibition());
        Long exhibitionId = exhibitionResp.getExhibitionId();

        List<Long> savedSessionIds = new ArrayList<>();
        MarketingExhibitionMaintainSessionReqVo sessionReqVo = reqVo.getSession();
        if (Objects.nonNull(sessionReqVo)) {
            sessionReqVo.setExhibitionId(exhibitionId);
            MarketingExhibitionSession session = sessionService.saveSessionOnly(sessionReqVo, exhibitionId, simpleUser);
            sessionService.syncPartners(session.getId(), sessionReqVo, simpleUser);
            savedSessionIds.add(session.getId());
        }

        List<Long> deletedSessionIds = normalizeOptionalIds(reqVo.getDeleteSessionIds());
        if (CollUtil.isNotEmpty(deletedSessionIds)) {
            validateSessionBelongs(exhibitionId, deletedSessionIds);
            sessionService.validateSessionCanDelete(exhibitionId, deletedSessionIds);
            sessionPartnerMapper.delete(new LambdaQueryWrapper<MarketingExhibitionSessionPartner>()
                    .in(MarketingExhibitionSessionPartner::getExhibitionSessionId, deletedSessionIds));
            sessionService.removeByIds(deletedSessionIds);
        }
        Long selectedSessionId = resolveSelectedSessionId(reqVo, exhibitionId);
        update(new LambdaUpdateWrapper<MarketingExhibition>()
                .set(MarketingExhibition::getSelectedSessionId, selectedSessionId)
                .setSql("version = IFNULL(version, 0) + 1")
                .eq(MarketingExhibition::getId, exhibitionId));
        sessionService.refreshExhibitionStatus(exhibitionId);

        MarketingExhibition saved = getById(exhibitionId);
        MarketingExhibitionMaintainSaveRespVo respVo = new MarketingExhibitionMaintainSaveRespVo();
        respVo.setExhibitionId(exhibitionId);
        respVo.setExhibitionVersion(Objects.nonNull(saved) ? saved.getVersion() : exhibitionResp.getVersion());
        respVo.setSavedSessionIds(savedSessionIds);
        respVo.setDeletedSessionIds(deletedSessionIds);
        respVo.setSelectedSessionId(selectedSessionId);
        return respVo;
    }

    /**
     * 校验展会存在。
     *
     * @param exhibitionId 展会 ID
     * @return 展会实体
     */
    public MarketingExhibition requireExhibition(Long exhibitionId) {
        if (!JHLongUtil.isNotNullOrZero(exhibitionId)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        MarketingExhibition exhibition = getById(exhibitionId);
        if (Objects.isNull(exhibition)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NOT_EXISTS);
        }
        return exhibition;
    }

    /**
     * 判断当前用户是否已星标。
     *
     * @param exhibitionId 展会 ID
     * @param simpleUser   当前用户
     * @return true：已星标
     */
    public boolean isFavorite(Long exhibitionId, SimpleUserInfo simpleUser) {
        return favoriteMapper.selectCount(new LambdaQueryWrapper<MarketingExhibitionFavorite>()
                .eq(MarketingExhibitionFavorite::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionFavorite::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionFavorite::getUserId, simpleUser.getUserId())
                .eq(MarketingExhibitionFavorite::getExhibitionId, exhibitionId)) > 0;
    }

    /**
     * 批量填充分页展示字段。
     *
     * @param records    分页记录
     * @param simpleUser 当前用户
     */
    public void fillPageRecords(List<? extends MarketingExhibitionPageRespVo> records, SimpleUserInfo simpleUser) {
        fillPageRecords(records, simpleUser, false);
    }

    /**
     * 批量填充分页展示字段。
     *
     * @param records                    分页记录
     * @param simpleUser                 当前用户
     * @param keepSelectedSessionPresent true：已有选中届次时保留原值，false：强制使用最新届次
     */
    public void fillPageRecords(List<? extends MarketingExhibitionPageRespVo> records,
                                SimpleUserInfo simpleUser,
                                boolean keepSelectedSessionPresent) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> exhibitionIds = records.stream().map(MarketingExhibitionPageRespVo::getExhibitionId).toList();
        Map<Long, MarketingExhibitionLatestSessionDto> latestSessionMap = sessionMapper.listLatestByExhibitionIds(exhibitionIds)
                .stream()
                .collect(Collectors.toMap(MarketingExhibitionLatestSessionDto::getExhibitionId, Function.identity(), (oldVal, newVal) -> oldVal));
        records.forEach(item -> {
            MarketingExhibitionLatestSessionDto latestSession = latestSessionMap.get(item.getExhibitionId());
            Long latestSessionId = null;
            if (Objects.nonNull(latestSession)) {
                latestSessionId = latestSession.getSessionId();
                item.setLatestSessionId(latestSessionId);
                item.setLatestSessionName(latestSession.getSessionName());
            }
            // 目录列表强制使用最新届次；我的展会保留用户已选届次，未选时默认最新届次。
            if (!keepSelectedSessionPresent || !JHLongUtil.isNotNullOrZero(item.getSelectedSessionId())) {
                item.setSelectedSessionId(latestSessionId);
            }
            // 分页 SQL 已按相同的最新届次规则计算状态，避免回填后与筛选条件不一致。
            item.setExhibitionStatusName(getStatusName(item.getExhibitionStatus()));
            item.setSourceName(getSourceTypeName(item.getSourceType()));
            item.setFavoriteFlag(Boolean.TRUE.equals(item.getFavoriteFlag()));
        });
        fillOptionsAndTags(records, simpleUser);
    }

    private Page<MarketingExhibitionFunnelRespVo> optionFunnel(MarketingExhibitionPageReqVo reqVo, MarketingExhibitionOptionTypeEnum optionType) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingExhibitionPageReqVo queryReqVo = Objects.nonNull(reqVo)
                ? BeanUtil.copyProperties(reqVo, MarketingExhibitionPageReqVo.class)
                : new MarketingExhibitionPageReqVo();
        List<Long> selectedOptionIds = MarketingExhibitionOptionTypeEnum.CATEGORY == optionType
                ? normalizeOptionalIds(queryReqVo.getCategoryOptionIds())
                : normalizeOptionalIds(queryReqVo.getFrequencyOptionIds());
        List<Long> funnelSortOptionIds = normalizeFunnelSortIds(queryReqVo.getFunnelSorts());
        List<Long> priorityOptionIds = CollUtil.isNotEmpty(funnelSortOptionIds)
                ? funnelSortOptionIds
                : selectedOptionIds;
        fillPageContext(queryReqVo, simpleUser);
        // 漏斗只保留普通查询上下文，清空其它漏斗字段。
        queryReqVo.setCategoryOptionIds(null);
        queryReqVo.setFrequencyOptionIds(null);
        queryReqVo.setExhibitionStatuses(null);
        queryReqVo.setFunnelSorts(null);
        return baseMapper.findOptionFunnel(new Page<>(queryReqVo.getPageNum(), queryReqVo.getPageSize()),
                queryReqVo, optionType.getCode(), priorityOptionIds);
    }

    private void fillPageContext(MarketingExhibitionPageReqVo reqVo, SimpleUserInfo simpleUser) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        reqVo.setTenantId(simpleUser.getTenantId());
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        reqVo.setSortSql(buildSortSql(reqVo.getSorts()));
    }

    /**
     * 构造展会列表排序 SQL。
     *
     * @param sorts 排序字段
     * @return 排序 SQL
     */
    public String buildSortSql(List<SortVO> sorts) {
        if (CollUtil.isEmpty(sorts)) {
            return DEFAULT_SORT_SQL;
        }
        List<String> orderItems = sorts.stream()
                .filter(item -> Objects.nonNull(item) && SORT_FIELD_MAP.containsKey(item.getSortKey()))
                .map(item -> SORT_FIELD_MAP.get(item.getSortKey()) + ("asc".equalsIgnoreCase(item.getSortValue()) ? " ASC" : " DESC"))
                .toList();
        if (CollUtil.isEmpty(orderItems)) {
            return DEFAULT_SORT_SQL;
        }
        return String.join(", ", orderItems) + ", me.id DESC";
    }

    private void validateSave(MarketingExhibitionSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)
                || CharSequenceUtil.isBlank(reqVo.getExhibitionName())
                || CollUtil.isEmpty(reqVo.getCategoryOptionIds())
                || !JHLongUtil.isNotNullOrZero(reqVo.getFrequencyOptionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        reqVo.setExhibitionName(CharSequenceUtil.trim(reqVo.getExhibitionName()));
        if (JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId()) && Objects.isNull(reqVo.getVersion())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VERSION_EMPTY);
        }
    }

    private void checkDuplicateName(MarketingExhibitionSaveReqVo reqVo, boolean insert) {
        LambdaQueryWrapper<MarketingExhibition> wrapper = new LambdaQueryWrapper<MarketingExhibition>()
                .eq(MarketingExhibition::getName, reqVo.getExhibitionName());
        if (!insert) {
            wrapper.ne(MarketingExhibition::getId, reqVo.getExhibitionId());
        }
        if (count(wrapper) > 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NAME_DUPLICATE);
        }
    }

    private MarketingExhibition buildInsertEntity(MarketingExhibitionSaveReqVo reqVo, SimpleUserInfo simpleUser) {
        MarketingExhibition exhibition = new MarketingExhibition();
        exhibition.setId(IdWorker.getId());
        exhibition.setName(reqVo.getExhibitionName());
        exhibition.setShortName(reqVo.getShortName());
        exhibition.setAliasNames(reqVo.getAliasNames());
        exhibition.setEnglishName(reqVo.getEnglishName());
        exhibition.setOfficialWebsite(reqVo.getOfficialWebsite());
        exhibition.setIntroduction(reqVo.getIntroduction());
        exhibition.setSourceType(MarketingExhibitionSourceTypeEnum.USER.getCode());
        exhibition.setExhibitionStatus(MarketingExhibitionStatusEnum.PENDING.getCode());
        exhibition.setStatusRefreshTime(new Date());
        exhibition.setVersion(0);
        exhibition.setOrgId(simpleUser.getOrgId());
        save(exhibition);
        return exhibition;
    }

    private MarketingExhibition updateExhibition(MarketingExhibitionSaveReqVo reqVo) {
        MarketingExhibition old = requireExhibition(reqVo.getExhibitionId());
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<MarketingExhibition>()
                .set(MarketingExhibition::getName, reqVo.getExhibitionName())
                .set(MarketingExhibition::getShortName, reqVo.getShortName())
                .set(MarketingExhibition::getAliasNames, reqVo.getAliasNames())
                .set(MarketingExhibition::getEnglishName, reqVo.getEnglishName())
                .set(MarketingExhibition::getOfficialWebsite, reqVo.getOfficialWebsite())
                .set(MarketingExhibition::getIntroduction, reqVo.getIntroduction())
                .setSql("version = version + 1")
                .eq(MarketingExhibition::getId, reqVo.getExhibitionId())
                .eq(MarketingExhibition::getVersion, reqVo.getVersion()));
        if (updated <= 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VERSION_CONFLICT);
        }
        old.setVersion(reqVo.getVersion() + 1);
        return old;
    }

    private void syncOptionRelations(Long exhibitionId,
                                     List<MarketingExhibitionOption> categories,
                                     MarketingExhibitionOption frequency,
                                     Long orgId) {
        optionRelMapper.delete(new LambdaQueryWrapper<MarketingExhibitionOptionRel>()
                .eq(MarketingExhibitionOptionRel::getExhibitionId, exhibitionId));
        List<MarketingExhibitionOption> options = new ArrayList<>(categories);
        options.add(frequency);
        options.forEach(option -> {
            int restored = optionRelMapper.restoreRelation(exhibitionId, option.getOptionType(), option.getId(),
                    option.getOptionName(), orgId);
            if (restored <= 0) {
                MarketingExhibitionOptionRel rel = new MarketingExhibitionOptionRel();
                rel.setId(IdWorker.getId());
                rel.setExhibitionId(exhibitionId);
                rel.setOptionId(option.getId());
                rel.setOptionType(option.getOptionType());
                rel.setOptionName(option.getOptionName());
                rel.setOrgId(orgId);
                optionRelMapper.insert(rel);
            }
        });
    }

    private void fillOptionsAndTags(List<? extends MarketingExhibitionPageRespVo> records, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> exhibitionIds = records.stream().map(MarketingExhibitionPageRespVo::getExhibitionId).toList();
        Map<Long, List<MarketingExhibitionOptionRelDto>> optionMap = optionRelMapper.listByExhibitionIds(exhibitionIds)
                .stream()
                .collect(Collectors.groupingBy(MarketingExhibitionOptionRelDto::getExhibitionId));
        Map<Long, List<MarketingExhibitionTagRespVo>> tagMap = tagMapper.listDisplayTagsByExhibitionIds(
                        exhibitionIds, simpleUser.getTenantId(), simpleUser.getOrgId())
                .stream()
                .collect(Collectors.groupingBy(MarketingExhibitionTagRespVo::getExhibitionId));
        records.forEach(item -> {
            List<MarketingExhibitionOptionRelDto> options = optionMap.getOrDefault(item.getExhibitionId(), Collections.emptyList());
            item.setCategories(options.stream()
                    .filter(option -> Objects.equals(option.getOptionType(), MarketingExhibitionOptionTypeEnum.CATEGORY.getCode()))
                    .map(this::buildOptionResp)
                    .toList());
            item.setFrequency(options.stream()
                    .filter(option -> Objects.equals(option.getOptionType(), MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode()))
                    .findFirst()
                    .map(this::buildOptionResp)
                    .orElse(null));
            item.setTags(tagMap.getOrDefault(item.getExhibitionId(), Collections.emptyList()));
        });
    }

    private MarketingExhibitionSessionDetailRespVo resolveSelectedSession(MarketingExhibition exhibition, Long requestSessionId) {
        if (!JHLongUtil.isNotNullOrZero(requestSessionId)) {
            return null;
        }
        MarketingExhibitionSessionDetailRespVo detail = getSessionDetailIfBelongs(exhibition.getId(), requestSessionId);
        if (Objects.isNull(detail)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        return detail;
    }

    private MarketingExhibitionSessionDetailRespVo getSessionDetailIfBelongs(Long exhibitionId, Long sessionId) {
        MarketingExhibitionSessionDetailRespVo detail = sessionService.detailIfExists(sessionId);
        if (Objects.nonNull(detail) && Objects.equals(detail.getExhibitionId(), exhibitionId)) {
            return detail;
        }
        if (Objects.nonNull(detail)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
        return null;
    }

    private MarketingExhibitionStatusEnum resolveStatus(MarketingExhibitionLatestSessionDto latestSession, Date now) {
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

    private Integer resolveExhibitionStatus(MarketingExhibition exhibition) {
        if (MarketingExhibitionStatusEnum.contains(exhibition.getExhibitionStatus())) {
            return exhibition.getExhibitionStatus();
        }
        MarketingExhibitionSession latest = sessionService.getLatestSession(exhibition.getId());
        if (Objects.isNull(latest)) {
            return MarketingExhibitionStatusEnum.PENDING.getCode();
        }
        MarketingExhibitionLatestSessionDto dto = new MarketingExhibitionLatestSessionDto();
        dto.setStartTime(latest.getStartTime());
        dto.setEndTime(latest.getEndTime());
        return resolveStatus(dto, new Date()).getCode();
    }

    private String getStatusName(Integer status) {
        MarketingExhibitionStatusEnum statusEnum = MarketingExhibitionStatusEnum.getByCode(status);
        return Objects.isNull(statusEnum) ? null : translate(statusEnum.getI18nKey());
    }

    private String getSourceTypeName(Integer sourceType) {
        MarketingExhibitionSourceTypeEnum sourceTypeEnum = MarketingExhibitionSourceTypeEnum.getByCode(sourceType);
        return Objects.isNull(sourceTypeEnum) ? null : translate(sourceTypeEnum.getI18nKey());
    }

    private String translate(String i18nKey) {
        return i18nConverter.convertConstant(i18nKey, UserLocaleContextHolder.getLocale());
    }

    private List<Long> normalizeIds(List<Long> ids) {
        List<Long> normalized = normalizeOptionalIds(ids);
        if (CollUtil.isEmpty(normalized)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        return normalized;
    }

    private List<Long> normalizeOptionalIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
    }

    /**
     * 规范化漏斗优先排序 ID，保留前端传入顺序。
     *
     * @param funnelSorts 漏斗排序值
     * @return 有效排序 ID
     */
    private List<Long> normalizeFunnelSortIds(List<String> funnelSorts) {
        if (CollUtil.isEmpty(funnelSorts)) {
            return Collections.emptyList();
        }
        List<Long> normalizedIds = new ArrayList<>();
        for (String funnelSort : funnelSorts) {
            if (CharSequenceUtil.isBlank(funnelSort)) {
                continue;
            }
            try {
                Long optionId = Long.valueOf(CharSequenceUtil.trim(funnelSort));
                if (JHLongUtil.isNotNullOrZero(optionId) && !normalizedIds.contains(optionId)) {
                    normalizedIds.add(optionId);
                }
            } catch (NumberFormatException ignored) {
                // 非法漏斗排序值不参与排序，避免影响正常候选查询。
            }
        }
        return normalizedIds;
    }

    private List<MarketingExhibitionDeleteCheckItemRespVo> buildDeleteCheckItems(List<Long> exhibitionIds) {
        Map<Long, MarketingExhibition> exhibitionMap = listByIds(exhibitionIds).stream()
                .collect(Collectors.toMap(MarketingExhibition::getId, Function.identity()));
        return exhibitionIds.stream()
                .map(exhibitionId -> buildDeleteCheckItem(exhibitionId, exhibitionMap.get(exhibitionId)))
                .toList();
    }

    private MarketingExhibitionDeleteCheckItemRespVo buildDeleteCheckItem(Long exhibitionId, MarketingExhibition exhibition) {
        MarketingExhibitionDeleteCheckItemRespVo item = new MarketingExhibitionDeleteCheckItemRespVo();
        item.setExhibitionId(exhibitionId);
        item.setExhibitionName(Objects.nonNull(exhibition) ? exhibition.getName() : null);
        if (Objects.isNull(exhibition)) {
            fillDeleteError(item, EdmErrorCode.MARKETING_EXHIBITION_NOT_EXISTS);
            item.setFavoriteCount(0L);
            item.setPlanCount(0L);
            return item;
        }
        long favoriteCount = defaultZero(baseMapper.countFavoriteReference(exhibitionId));
        long planCount = defaultZero(baseMapper.countPlanReference(exhibitionId));
        item.setFavoriteCount(favoriteCount);
        item.setPlanCount(planCount);
        if (favoriteCount > 0) {
            fillDeleteError(item, EdmErrorCode.MARKETING_EXHIBITION_FAVORITED_NOT_DELETE);
            return item;
        }
        if (planCount > 0) {
            fillDeleteError(item, EdmErrorCode.MARKETING_EXHIBITION_PLAN_RELATED_NOT_DELETE);
            return item;
        }
        item.setAllowDelete(Boolean.TRUE);
        return item;
    }

    private long defaultZero(Long value) {
        return Objects.nonNull(value) ? value : 0L;
    }

    private void fillDeleteError(MarketingExhibitionDeleteCheckItemRespVo item, IResultCode errorCode) {
        item.setAllowDelete(Boolean.FALSE);
        item.setErrorCode(errorCode.getCode());
        item.setErrorMsg(translate(String.valueOf(errorCode.getCode())));
    }

    private IResultCode resolveFirstDeleteError(List<MarketingExhibitionDeleteCheckItemRespVo> failedItems) {
        Integer errorCode = failedItems.get(0).getErrorCode();
        if (Objects.equals(errorCode, EdmErrorCode.MARKETING_EXHIBITION_FAVORITED_NOT_DELETE.getCode())) {
            return EdmErrorCode.MARKETING_EXHIBITION_FAVORITED_NOT_DELETE;
        }
        if (Objects.equals(errorCode, EdmErrorCode.MARKETING_EXHIBITION_PLAN_RELATED_NOT_DELETE.getCode())) {
            return EdmErrorCode.MARKETING_EXHIBITION_PLAN_RELATED_NOT_DELETE;
        }
        return EdmErrorCode.MARKETING_EXHIBITION_NOT_EXISTS;
    }

    private void upsertFavorite(Long exhibitionId, SimpleUserInfo simpleUser, Date favoriteTime) {
        MarketingExhibitionFavorite existed = favoriteMapper.selectOne(new LambdaQueryWrapper<MarketingExhibitionFavorite>()
                .eq(MarketingExhibitionFavorite::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionFavorite::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionFavorite::getUserId, simpleUser.getUserId())
                .eq(MarketingExhibitionFavorite::getExhibitionId, exhibitionId));
        if (Objects.nonNull(existed)) {
            return;
        }
        int restored = favoriteMapper.restoreFavorite(simpleUser.getTenantId(), simpleUser.getOrgId(), simpleUser.getUserId(), exhibitionId, favoriteTime);
        if (restored > 0) {
            return;
        }
        MarketingExhibitionFavorite favorite = new MarketingExhibitionFavorite();
        favorite.setId(IdWorker.getId());
        favorite.setExhibitionId(exhibitionId);
        favorite.setUserId(simpleUser.getUserId());
        favorite.setFavoriteTime(favoriteTime);
        favorite.setOrgId(simpleUser.getOrgId());
        favoriteMapper.insert(favorite);
    }

    private void validateSessionBelongs(Long exhibitionId, List<Long> sessionIds) {
        long count = sessionService.count(new LambdaQueryWrapper<MarketingExhibitionSession>()
                .eq(MarketingExhibitionSession::getExhibitionId, exhibitionId)
                .in(MarketingExhibitionSession::getId, sessionIds));
        if (count != sessionIds.size()) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_NOT_EXISTS);
        }
    }

    private Long resolveSelectedSessionId(MarketingExhibitionMaintainSaveReqVo reqVo, Long exhibitionId) {
        if (JHLongUtil.isNotNullOrZero(reqVo.getSelectedSessionId())) {
            validateSessionBelongs(exhibitionId, List.of(reqVo.getSelectedSessionId()));
            return reqVo.getSelectedSessionId();
        }
        MarketingExhibitionSession latest = sessionService.getLatestSession(exhibitionId);
        return Objects.nonNull(latest) ? latest.getId() : null;
    }

    private void fillDetailOptionsAndTags(MarketingExhibitionDetailRespVo detail, SimpleUserInfo simpleUser) {
        List<MarketingExhibitionOptionRelDto> options = optionRelMapper.listByExhibitionIds(List.of(detail.getExhibitionId()));
        detail.setCategories(options.stream()
                .filter(option -> Objects.equals(option.getOptionType(), MarketingExhibitionOptionTypeEnum.CATEGORY.getCode()))
                .map(this::buildOptionResp)
                .toList());
        detail.setFrequency(options.stream()
                .filter(option -> Objects.equals(option.getOptionType(), MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode()))
                .findFirst()
                .map(this::buildOptionResp)
                .orElse(null));
        detail.setTags(tagMapper.listDisplayTagsByExhibitionIds(List.of(detail.getExhibitionId()),
                simpleUser.getTenantId(), simpleUser.getOrgId()));
    }

    private MarketingExhibitionOptionRespVo buildOptionResp(MarketingExhibitionOptionRelDto option) {
        MarketingExhibitionOptionRespVo respVo = new MarketingExhibitionOptionRespVo();
        respVo.setOptionId(option.getOptionId());
        respVo.setOptionName(option.getOptionName());
        return respVo;
    }
}
