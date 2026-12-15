package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetCategoryRelMapper;
import com.huake.erp.asset.entity.AssetCategoryRel;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产档案-分类关联 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetCategoryRelService extends ServiceImpl<AssetCategoryRelMapper, AssetCategoryRel> implements IService<AssetCategoryRel> {

    /**
     * 资产分类停用闸门的宿主范围：档案 + 五类单据明细。标准规格物品不在其中，它是基础档案不是单据
     */
    private static final List<Integer> BILL_HOST_TYPES = List.of(
            AssetCategoryHostTypeEnum.ASSET_INFO.getValue(),
            AssetCategoryHostTypeEnum.PURCHASE_DETAIL.getValue(),
            AssetCategoryHostTypeEnum.ENTRY_DETAIL.getValue(),
            AssetCategoryHostTypeEnum.RECEIVE_DETAIL.getValue(),
            AssetCategoryHostTypeEnum.RETURN_DETAIL.getValue(),
            AssetCategoryHostTypeEnum.DISPOSE_DETAIL.getValue());

    /**
     * 按分类统计引用条数
     *
     * @param categoryIds 分类id集合
     * @param hostType    宿主类型，为空表示不限（见 AssetCategoryHostTypeEnum）
     * @return 分类id -> 引用条数
     */
    public Map<Long, Integer> countGroupByCategory(Collection<Long> categoryIds, Integer hostType) {
        if (CollUtil.isEmpty(categoryIds)) {
            return MapUtil.newHashMap();
        }
        Map<Long, Integer> result = MapUtil.newHashMap();
        for (Map<String, Object> row : baseMapper.countGroupByCategory(categoryIds, hostType,
                SecurityUtil.getUser().getOrgId())) {
            Object categoryId = row.get("category_id");
            Object refCount = row.get("ref_count");
            if (categoryId instanceof Number id && refCount instanceof Number count) {
                result.put(id.longValue(), count.intValue());
            }
        }
        return result;
    }

    /**
     * 分类被任意宿主（标准物/档案/采购明细/入库明细/领用明细/归还明细/处置明细）引用的总条数
     *
     * @param categoryIds 分类id集合
     * @return 引用条数
     */
    public int countReference(Collection<Long> categoryIds) {
        return countGroupByCategory(categoryIds, null).values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * 分类被业务单据（档案与采购/入库/领用/归还/处置明细）引用的条数，供分类停用闸门使用。
     * 与 {@link #countReference} 的区别只在不计入标准规格物品，宿主范围见 {@link #BILL_HOST_TYPES}
     *
     * @param categoryIds 分类id集合（本级 + 全部子孙）
     * @return 引用条数，入参为空返回 0
     */
    public int countBillReference(Collection<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return NumberConstants.ZERO;
        }
        Long count = count(new LambdaQueryWrapper<AssetCategoryRel>()
                .in(AssetCategoryRel::getCategoryId, categoryIds)
                .in(AssetCategoryRel::getHostType, BILL_HOST_TYPES)
                .eq(AssetCategoryRel::getOrgId, SecurityUtil.getUser().getOrgId()));
        return ObjectUtil.isNull(count) ? NumberConstants.ZERO : count.intValue();
    }

    /**
     * 覆盖式保存宿主的分类关联（先按宿主物理删除，再批量落库）
     *
     * @param hostId      宿主id
     * @param hostType    宿主类型，见 AssetCategoryHostTypeEnum
     * @param categoryIds 分类id集合，为空表示只清理
     */
    public void saveRel(Long hostId, Integer hostType, List<Long> categoryIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        saveRel(hostId, hostType, categoryIds, user.getOrgId(), user.getTenantId());
    }

    /**
     * 覆盖式保存宿主的分类关联，组织与租户由调用方指定
     * （单据审核回调里登录人是审批人，建档数据的归属必须锚定单据而非审批人）
     *
     * @param hostId      宿主id
     * @param hostType    宿主类型，见 AssetCategoryHostTypeEnum
     * @param categoryIds 分类id集合，为空表示只清理
     * @param orgId       组织id
     * @param tenantId    租户id
     */
    public void saveRel(Long hostId, Integer hostType, List<Long> categoryIds, Long orgId, Long tenantId) {
        removeByHost(CollUtil.toList(hostId), hostType, orgId);
        if (CollUtil.isEmpty(categoryIds)) {
            return;
        }
        Set<Long> distinctIds = new LinkedHashSet<>(categoryIds);
        List<AssetCategoryRel> relList = distinctIds.stream().filter(Objects::nonNull).map(categoryId -> {
            AssetCategoryRel rel = new AssetCategoryRel();
            rel.setHostId(hostId);
            rel.setHostType(hostType);
            rel.setCategoryId(categoryId);
            rel.setOrgId(orgId);
            rel.setTenantId(tenantId);
            return rel;
        }).toList();
        if (CollUtil.isNotEmpty(relList)) {
            saveBatch(relList);
        }
    }

    /**
     * 覆盖式批量保存多个宿主的分类关联：一次清理 + 一次批量落库，
     * 供整单明细重建时避免逐行 saveRel
     *
     * @param categoryIdsByHost 宿主id -> 分类id集合
     * @param hostType          宿主类型，见 AssetCategoryHostTypeEnum
     * @param orgId             组织id
     * @param tenantId          租户id
     */
    public void saveRelBatch(Map<Long, List<Long>> categoryIdsByHost, Integer hostType, Long orgId, Long tenantId) {
        if (MapUtil.isEmpty(categoryIdsByHost)) {
            return;
        }
        removeByHost(categoryIdsByHost.keySet(), hostType, orgId);
        List<AssetCategoryRel> relList = new ArrayList<>();
        categoryIdsByHost.forEach((hostId, categoryIds) -> {
            if (ObjectUtil.isNull(hostId) || CollUtil.isEmpty(categoryIds)) {
                return;
            }
            for (Long categoryId : new LinkedHashSet<>(categoryIds)) {
                if (Objects.isNull(categoryId)) {
                    continue;
                }
                AssetCategoryRel rel = new AssetCategoryRel();
                rel.setHostId(hostId);
                rel.setHostType(hostType);
                rel.setCategoryId(categoryId);
                rel.setOrgId(orgId);
                rel.setTenantId(tenantId);
                relList.add(rel);
            }
        });
        if (CollUtil.isNotEmpty(relList)) {
            saveBatch(relList);
        }
    }

    /**
     * 按宿主物理删除分类关联（本表无 delete_flag，remove 即物理删除）
     *
     * @param hostIds  宿主id集合
     * @param hostType 宿主类型
     */
    public void removeByHost(Collection<Long> hostIds, Integer hostType) {
        removeByHost(hostIds, hostType, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 按宿主物理删除分类关联，组织由调用方指定
     *
     * @param hostIds  宿主id集合
     * @param hostType 宿主类型
     * @param orgId    组织id
     */
    public void removeByHost(Collection<Long> hostIds, Integer hostType, Long orgId) {
        if (CollUtil.isEmpty(hostIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<AssetCategoryRel>()
                .in(AssetCategoryRel::getHostId, hostIds)
                .eq(AssetCategoryRel::getHostType, hostType)
                .eq(AssetCategoryRel::getOrgId, orgId));
    }

    /**
     * 批量取宿主的分类id集合
     *
     * @param hostIds  宿主id集合
     * @param hostType 宿主类型
     * @return 宿主id -> 分类id集合
     */
    public Map<Long, List<Long>> mapCategoryIdsByHost(Collection<Long> hostIds, Integer hostType) {
        return mapCategoryIdsByHost(hostIds, hostType, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 批量取宿主的分类id集合，组织由调用方指定（审批回调里登录人是审批人，必须锚定单据组织）
     *
     * @param hostIds  宿主id集合
     * @param hostType 宿主类型
     * @param orgId    组织id
     * @return 宿主id -> 分类id集合
     */
    public Map<Long, List<Long>> mapCategoryIdsByHost(Collection<Long> hostIds, Integer hostType, Long orgId) {
        if (CollUtil.isEmpty(hostIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetCategoryRel> relList = list(new LambdaQueryWrapper<AssetCategoryRel>()
                .select(AssetCategoryRel::getHostId, AssetCategoryRel::getCategoryId)
                .in(AssetCategoryRel::getHostId, hostIds)
                .eq(AssetCategoryRel::getHostType, hostType)
                .eq(AssetCategoryRel::getOrgId, orgId));
        return relList.stream().collect(Collectors.groupingBy(AssetCategoryRel::getHostId,
                Collectors.mapping(AssetCategoryRel::getCategoryId, Collectors.toList())));
    }
}
