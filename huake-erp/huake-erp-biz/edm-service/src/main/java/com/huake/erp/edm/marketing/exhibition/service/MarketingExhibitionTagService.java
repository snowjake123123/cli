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
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionTagMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionTagRelMapper;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionTag;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionTagRel;
import com.huake.erp.model.edm.enums.MarketingExhibitionTagScopeEnum;
import com.huake.erp.model.edm.enums.MarketingExhibitionTagSourceTypeEnum;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionTagUsedDto;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagRelationListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagRelationSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagSaveItemReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagDeleteCheckItemRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagDeleteCheckRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRelationItemRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRelationListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagSaveRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 展会标签服务。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Service
public class MarketingExhibitionTagService extends ServiceImpl<MarketingExhibitionTagMapper, MarketingExhibitionTag> {

    @Resource
    private MarketingExhibitionService exhibitionService;

    @Resource
    private MarketingExhibitionTagRelMapper tagRelMapper;

    /**
     * 查询当前组织可维护标签。
     *
     * @param reqVo 查询入参
     * @return 标签列表
     */
    public List<MarketingExhibitionTagListRespVo> list(MarketingExhibitionTagListReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return baseMapper.listOrgTags(simpleUser.getTenantId(), simpleUser.getOrgId());
    }

    /**
     * 批量保存当前组织标签。
     *
     * @param reqVo 保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionTagSaveRespVo saveTags(MarketingExhibitionTagSaveReqVo reqVo) {
        if (Objects.isNull(reqVo) || (CollUtil.isEmpty(reqVo.getTags()) && CollUtil.isEmpty(reqVo.getDeleteTagIds()))) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> deleteTagIds = normalizeOptionalIds(reqVo.getDeleteTagIds());
        List<MarketingExhibitionTagDeleteCheckItemRespVo> usedDeleteItems = Collections.emptyList();
        if (CollUtil.isNotEmpty(deleteTagIds)) {
            usedDeleteItems = deleteCheckItems(deleteTagIds, simpleUser).stream()
                    .filter(item -> Boolean.TRUE.equals(item.getUsedFlag()))
                    .toList();
            deleteOrgTags(deleteTagIds, simpleUser);
        }
        List<MarketingExhibitionTagRespVo> savedTags = saveOrUpdateOrgTags(reqVo.getTags(), simpleUser);
        MarketingExhibitionTagSaveRespVo respVo = new MarketingExhibitionTagSaveRespVo();
        respVo.setSavedTags(savedTags);
        respVo.setDeletedCount(deleteTagIds.size());
        respVo.setUsedDeleteItems(usedDeleteItems);
        return respVo;
    }

    /**
     * 删除标签前检查。
     *
     * @param reqVo 检查入参
     * @return 检查结果
     */
    public MarketingExhibitionTagDeleteCheckRespVo deleteCheck(MarketingExhibitionTagDeleteCheckReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> tagIds = normalizeIds(Objects.nonNull(reqVo) ? reqVo.getTagIds() : null);
        List<MarketingExhibitionTagDeleteCheckItemRespVo> items = deleteCheckItems(tagIds, simpleUser);
        MarketingExhibitionTagDeleteCheckRespVo respVo = new MarketingExhibitionTagDeleteCheckRespVo();
        respVo.setItems(items);
        respVo.setHasUsed(items.stream().anyMatch(item -> Boolean.TRUE.equals(item.getUsedFlag())));
        return respVo;
    }

    /**
     * 查询展会标签关系弹窗数据。
     *
     * @param reqVo 查询入参
     * @return 标签关系数据
     */
    public MarketingExhibitionTagRelationListRespVo relationList(MarketingExhibitionTagRelationListReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        exhibitionService.requireExhibition(reqVo.getExhibitionId());
        List<MarketingExhibitionTagRelationItemRespVo> tags = baseMapper.listRelationTags(
                reqVo, simpleUser.getTenantId(), simpleUser.getOrgId());
        List<Long> selectedTagIds = tags.stream()
                .filter(tag -> Objects.equals(tag.getSystemFlag(), 0))
                .filter(tag -> Boolean.TRUE.equals(tag.getSelectedFlag()))
                .map(MarketingExhibitionTagRelationItemRespVo::getTagId)
                .toList();
        MarketingExhibitionTagRelationListRespVo respVo = new MarketingExhibitionTagRelationListRespVo();
        respVo.setExhibitionId(reqVo.getExhibitionId());
        respVo.setSelectedTagIds(selectedTagIds);
        respVo.setTags(tags);
        return respVo;
    }

    /**
     * 保存当前组织展会标签关系。
     *
     * @param reqVo 保存入参
     * @return true：保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean relationSave(MarketingExhibitionTagRelationSaveReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        exhibitionService.requireExhibition(reqVo.getExhibitionId());
        List<Long> tagIds = normalizeOptionalIds(reqVo.getTagIds());
        List<MarketingExhibitionTag> tags = requireOrgTags(tagIds, simpleUser);
        tagRelMapper.delete(new LambdaQueryWrapper<MarketingExhibitionTagRel>()
                .eq(MarketingExhibitionTagRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTagRel::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTagRel::getExhibitionId, reqVo.getExhibitionId())
                .eq(MarketingExhibitionTagRel::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode()));
        if (CollUtil.isNotEmpty(tags)) {
            List<MarketingExhibitionTagRel> relations = tags.stream()
                    .map(tag -> buildTagRel(reqVo.getExhibitionId(), tag, simpleUser))
                    .toList();
            relations.forEach(item -> {
                int restored = tagRelMapper.restoreRelation(simpleUser.getTenantId(), simpleUser.getOrgId(),
                        item.getExhibitionId(), item.getTagId(), item.getTagScope());
                if (restored <= 0) {
                    tagRelMapper.insert(item);
                }
            });
        }
        return Boolean.TRUE;
    }

    private List<MarketingExhibitionTagRespVo> saveOrUpdateOrgTags(List<MarketingExhibitionTagSaveItemReqVo> tagReqVos,
                                                                   SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(tagReqVos)) {
            return Collections.emptyList();
        }
        validateRequestTagNames(tagReqVos);
        List<Long> updateIds = tagReqVos.stream()
                .map(MarketingExhibitionTagSaveItemReqVo::getTagId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        Map<Long, MarketingExhibitionTag> oldTagMap = requireOrgTags(updateIds, simpleUser).stream()
                .collect(Collectors.toMap(MarketingExhibitionTag::getId, Function.identity()));
        return tagReqVos.stream()
                .map(item -> saveOrUpdateOrgTag(item, oldTagMap, simpleUser))
                .toList();
    }

    private MarketingExhibitionTagRespVo saveOrUpdateOrgTag(MarketingExhibitionTagSaveItemReqVo reqVo,
                                                            Map<Long, MarketingExhibitionTag> oldTagMap,
                                                            SimpleUserInfo simpleUser) {
        String tagName = CharSequenceUtil.trim(reqVo.getTagName());
        String color = CharSequenceUtil.trim(reqVo.getColor());
        if (CharSequenceUtil.isBlank(tagName) || CharSequenceUtil.isBlank(color)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
        }
        checkNameDuplicate(reqVo.getTagId(), tagName, simpleUser);
        if (JHLongUtil.isNotNullOrZero(reqVo.getTagId())) {
            MarketingExhibitionTag oldTag = oldTagMap.get(reqVo.getTagId());
            if (Objects.isNull(oldTag)) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_TAG_INVALID);
            }
            update(new LambdaUpdateWrapper<MarketingExhibitionTag>()
                    .set(MarketingExhibitionTag::getTagName, tagName)
                    .set(MarketingExhibitionTag::getColor, color)
                    .eq(MarketingExhibitionTag::getTenantId, simpleUser.getTenantId())
                    .eq(MarketingExhibitionTag::getOrgId, simpleUser.getOrgId())
                    .eq(MarketingExhibitionTag::getId, reqVo.getTagId())
                    .eq(MarketingExhibitionTag::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode()));
            oldTag.setTagName(tagName);
            oldTag.setColor(color);
            return buildTagResp(oldTag);
        }
        int restored = baseMapper.restoreOrgTagByName(simpleUser.getTenantId(), simpleUser.getOrgId(), tagName, color);
        MarketingExhibitionTag tag = findOrgTagByName(tagName, simpleUser);
        if (restored <= 0 || Objects.isNull(tag)) {
            tag = new MarketingExhibitionTag();
            tag.setId(IdWorker.getId());
            tag.setTagScope(MarketingExhibitionTagScopeEnum.ORG.getCode());
            tag.setTagName(tagName);
            tag.setColor(color);
            tag.setSourceType(MarketingExhibitionTagSourceTypeEnum.USER.getCode());
            tag.setOrgId(simpleUser.getOrgId());
            save(tag);
        }
        return buildTagResp(tag);
    }

    private void validateRequestTagNames(List<MarketingExhibitionTagSaveItemReqVo> tagReqVos) {
        Set<String> tagNames = new HashSet<>();
        for (MarketingExhibitionTagSaveItemReqVo item : tagReqVos) {
            if (Objects.isNull(item)) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
            }
            String tagName = CharSequenceUtil.trim(item.getTagName());
            if (CharSequenceUtil.isBlank(tagName)) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PARAM_EMPTY);
            }
            if (!tagNames.add(tagName)) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NAME_DUPLICATE);
            }
        }
    }

    private void checkNameDuplicate(Long tagId, String tagName, SimpleUserInfo simpleUser) {
        LambdaQueryWrapper<MarketingExhibitionTag> wrapper = new LambdaQueryWrapper<MarketingExhibitionTag>()
                .eq(MarketingExhibitionTag::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTag::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTag::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode())
                .eq(MarketingExhibitionTag::getTagName, tagName);
        if (JHLongUtil.isNotNullOrZero(tagId)) {
            wrapper.ne(MarketingExhibitionTag::getId, tagId);
        }
        if (count(wrapper) > 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_NAME_DUPLICATE);
        }
    }

    private MarketingExhibitionTag findOrgTagByName(String tagName, SimpleUserInfo simpleUser) {
        return getOne(new LambdaQueryWrapper<MarketingExhibitionTag>()
                .eq(MarketingExhibitionTag::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTag::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTag::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode())
                .eq(MarketingExhibitionTag::getTagName, tagName), false);
    }

    private void deleteOrgTags(List<Long> tagIds, SimpleUserInfo simpleUser) {
        requireOrgTags(tagIds, simpleUser);
        remove(new LambdaQueryWrapper<MarketingExhibitionTag>()
                .eq(MarketingExhibitionTag::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTag::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTag::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode())
                .in(MarketingExhibitionTag::getId, tagIds));
        tagRelMapper.delete(new LambdaQueryWrapper<MarketingExhibitionTagRel>()
                .eq(MarketingExhibitionTagRel::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTagRel::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTagRel::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode())
                .in(MarketingExhibitionTagRel::getTagId, tagIds));
    }

    private List<MarketingExhibitionTagDeleteCheckItemRespVo> deleteCheckItems(List<Long> tagIds, SimpleUserInfo simpleUser) {
        requireOrgTags(tagIds, simpleUser);
        Map<Long, MarketingExhibitionTagUsedDto> usedMap = baseMapper.countUsedByTagIds(tagIds, simpleUser.getTenantId(), simpleUser.getOrgId())
                .stream()
                .collect(Collectors.toMap(MarketingExhibitionTagUsedDto::getTagId, Function.identity()));
        return tagIds.stream()
                .map(tagId -> buildDeleteCheckItem(tagId, usedMap.get(tagId), simpleUser))
                .toList();
    }

    private MarketingExhibitionTagDeleteCheckItemRespVo buildDeleteCheckItem(Long tagId,
                                                                             MarketingExhibitionTagUsedDto usedDto,
                                                                             SimpleUserInfo simpleUser) {
        MarketingExhibitionTagDeleteCheckItemRespVo item = new MarketingExhibitionTagDeleteCheckItemRespVo();
        item.setTagId(tagId);
        item.setTagName(Objects.nonNull(usedDto) ? usedDto.getTagName() : null);
        long usedCount = Objects.nonNull(usedDto) && Objects.nonNull(usedDto.getUsedCount()) ? usedDto.getUsedCount() : 0L;
        item.setUsedCount(usedCount);
        item.setUsedFlag(usedCount > 0);
        item.setExampleExhibitionNames(usedCount > 0
                ? baseMapper.listExampleExhibitionNames(tagId, simpleUser.getTenantId(), simpleUser.getOrgId())
                : Collections.emptyList());
        return item;
    }

    private List<MarketingExhibitionTag> requireOrgTags(List<Long> tagIds, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(tagIds)) {
            return Collections.emptyList();
        }
        List<MarketingExhibitionTag> tags = list(new LambdaQueryWrapper<MarketingExhibitionTag>()
                .eq(MarketingExhibitionTag::getTenantId, simpleUser.getTenantId())
                .eq(MarketingExhibitionTag::getOrgId, simpleUser.getOrgId())
                .eq(MarketingExhibitionTag::getTagScope, MarketingExhibitionTagScopeEnum.ORG.getCode())
                .in(MarketingExhibitionTag::getId, tagIds));
        if (tags.size() != tagIds.size()) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_TAG_INVALID);
        }
        return tags;
    }

    private MarketingExhibitionTagRel buildTagRel(Long exhibitionId, MarketingExhibitionTag tag, SimpleUserInfo simpleUser) {
        MarketingExhibitionTagRel rel = new MarketingExhibitionTagRel();
        rel.setId(IdWorker.getId());
        rel.setExhibitionId(exhibitionId);
        rel.setTagId(tag.getId());
        rel.setTagScope(MarketingExhibitionTagScopeEnum.ORG.getCode());
        rel.setOrgId(simpleUser.getOrgId());
        return rel;
    }

    private MarketingExhibitionTagRespVo buildTagResp(MarketingExhibitionTag tag) {
        MarketingExhibitionTagRespVo respVo = BeanUtil.copyProperties(tag, MarketingExhibitionTagRespVo.class);
        respVo.setTagId(tag.getId());
        respVo.setSystemFlag(Objects.equals(tag.getTagScope(), MarketingExhibitionTagScopeEnum.SYSTEM.getCode()) ? 1 : 0);
        respVo.setSelectedFlag(Boolean.FALSE);
        return respVo;
    }

    private List<Long> normalizeIds(List<Long> ids) {
        List<Long> normalized = normalizeOptionalIds(ids);
        if (CollUtil.isEmpty(normalized)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_TAG_INVALID);
        }
        return normalized;
    }

    private List<Long> normalizeOptionalIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
    }
}
