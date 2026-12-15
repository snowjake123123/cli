package com.huake.erp.asset.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetStandardItemMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.vo.req.AssetStandardItemPageVo;
import com.huake.erp.asset.vo.req.AssetStandardItemQueryVo;
import com.huake.erp.asset.vo.req.AssetStandardItemReqVo;
import com.huake.erp.asset.vo.resp.AssetStandardItemResp;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产标准规格物品 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Slf4j
@Service
public class AssetStandardItemService extends ServiceImpl<AssetStandardItemMapper, AssetStandardItem> implements IService<AssetStandardItem> {

    private static final String STATUS_COLUMN = "status";
    private static final String COL_ORG_ID = "org_id";
    private static final String COL_STANDARD_ITEM_ID = "standard_item_id";
    private static final String COL_UPDATE_TIME = "update_time";
    private static final int MAGNIFIER_LIMIT = 50;
    private static final String CATEGORY_NAMES_SEPARATOR = ",";

    /**
     * 关键字模糊匹配列：列名固定，不接受前端传入列名
     */
    private static final List<String> KEYWORD_COLUMNS =
            List.of("bill_code", "spec_name", "spec_model", "meter_unit_name");

    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private AssetInfoMapper assetInfoMapper;

    /**
     * 标准规格物品分页（手写 XML 取数，分类过滤走 asset_category_rel 的 exists）
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetStandardItemResp>> getStandardItemPage(AssetStandardItemPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
        Page<AssetStandardItemResp> data = baseMapper.findStandardItemPage(new Page<>(pageNum, pageSize), pageVo);
        fillResp(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 放大镜（只返回启用项，最多 50 条，不返回停用项）
     *
     * @param queryVo 入参
     * @return 启用项集合
     */
    public BaseResult<List<AssetStandardItemResp>> listStandardItems(AssetStandardItemQueryVo queryVo) {
        QueryWrapper<AssetStandardItem> wrapper = buildQueryWrapper(queryVo.getKeyword(),
                CollUtil.toList(EnableDisableEnum.ENABLE.getValue()));
        wrapper.orderByDesc(COL_UPDATE_TIME, COL_STANDARD_ITEM_ID);
        Page<AssetStandardItem> entityPage = page(new Page<>(1L, MAGNIFIER_LIMIT, false), wrapper);
        if (CollUtil.isEmpty(entityPage.getRecords())) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(toRespList(entityPage.getRecords()));
    }

    /**
     * 标准规格物品详情
     *
     * @param standardItemId 主键
     * @return 详情
     */
    public BaseResult<AssetStandardItemResp> getStandardItemDetail(Long standardItemId) {
        AssetStandardItem item = requireOwnedItem(standardItemId);
        return BaseResult.ofSuccess(toRespList(CollUtil.toList(item)).get(0));
    }

    /**
     * 新增标准规格物品（规格编号可手填、不填由编码规则取号，分类覆盖式写关联表）
     *
     * @param reqVo 入参
     * @return 新增条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insertStandardItem(AssetStandardItemReqVo reqVo) {
        String specName = requireSpecName(reqVo.getSpecName());
        List<Long> categoryIds = requireCategoryIds(reqVo.getCategoryIds());

        SecurityUserInfo user = SecurityUtil.getUser();
        AssetStandardItem item = new AssetStandardItem();
        item.setStandardItemId(IdWorker.getId());
        item.setSpecName(specName);
        item.setSpecModel(blankToEmpty(reqVo.getSpecModel()));
        item.setMeterUnitName(blankToEmpty(reqVo.getMeterUnitName()));
        item.setRemark(blankToEmpty(reqVo.getRemark()));
        item.setOrgId(user.getOrgId());
        item.setTenantId(user.getTenantId());
        item.setStatus(EnableDisableEnum.ENABLE.getValue());
        item.setBillCode(generateBillCode(reqVo.getBillCode(), item.getStandardItemId(), user));
        int rows = baseMapper.insert(item);
        categoryRelService.saveRel(item.getStandardItemId(), AssetCategoryHostTypeEnum.STANDARD_ITEM.getValue(), categoryIds);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 修改标准规格物品（规格编号与启停状态不经本接口变更）
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateStandardItem(AssetStandardItemReqVo reqVo) {
        if (ObjectUtil.isEmpty(reqVo.getStandardItemId())) {
            throw new ServiceException(AssetErrorCode.ASSET_STANDARD_ID_NOT_NULL);
        }
        String specName = requireSpecName(reqVo.getSpecName());
        List<Long> categoryIds = requireCategoryIds(reqVo.getCategoryIds());
        requireOwnedItem(reqVo.getStandardItemId());

        AssetStandardItem item = new AssetStandardItem();
        item.setStandardItemId(reqVo.getStandardItemId());
        item.setSpecName(specName);
        item.setSpecModel(blankToEmpty(reqVo.getSpecModel()));
        item.setMeterUnitName(blankToEmpty(reqVo.getMeterUnitName()));
        item.setRemark(blankToEmpty(reqVo.getRemark()));
        int rows = baseMapper.updateById(item);
        categoryRelService.saveRel(item.getStandardItemId(), AssetCategoryHostTypeEnum.STANDARD_ITEM.getValue(), categoryIds);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 删除标准规格物品（物理删除，被资产档案引用则阻止）
     *
     * @param standardItemIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteStandardItem(List<Long> standardItemIdList) {
        List<Long> ids = requireDistinctIds(standardItemIdList);
        checkOperableIds(ids);
        int refCount = countAssetReference(ids);
        if (refCount > NumberConstants.ZERO) {
            throw new ServiceException(AssetErrorCode.ASSET_STANDARD_REFERENCED, refCount);
        }
        int rows = baseMapper.physicalBatchDelete(ids);
        categoryRelService.removeByHost(ids, AssetCategoryHostTypeEnum.STANDARD_ITEM.getValue());
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 启用/停用（停用后下拉与导入匹配不可选，存量资产档案不受影响）
     *
     * @param reqVo 入参
     * @return 影响条数
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> ids = requireDistinctIds(reqVo.getIdList());
        checkOperableIds(ids);
        return BaseResult.ofSuccess(baseMapper.enableOrDisable(ids, reqVo.getStatus(), STATUS_COLUMN));
    }

    /**
     * 放大镜查询条件：org 锚定登录人，状态按传入集合过滤，关键字在固定四列（编号/规格名/型号/计量单位）做嵌套 or 模糊，
     * 列名取自常量，不接受前端传列名
     *
     * @param keyword    关键字，空白则不加模糊条件
     * @param statusList 启停状态集合，空集合不加状态条件
     * @return 查询包装器
     */
    private QueryWrapper<AssetStandardItem> buildQueryWrapper(String keyword, List<Integer> statusList) {
        QueryWrapper<AssetStandardItem> wrapper = new QueryWrapper<AssetStandardItem>()
                .eq(COL_ORG_ID, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(statusList)) {
            wrapper.in(STATUS_COLUMN, statusList);
        }
        String trimKeyword = CharSequenceUtil.trim(keyword);
        if (CharSequenceUtil.isNotEmpty(trimKeyword)) {
            wrapper.and(nested -> {
                for (int i = 0; i < KEYWORD_COLUMNS.size(); i++) {
                    if (i > 0) {
                        nested.or();
                    }
                    nested.like(KEYWORD_COLUMNS.get(i), trimKeyword);
                }
            });
        }
        return wrapper;
    }

    /**
     * 实体转响应并补显分类名与人员姓名（详情复用，故返回列表）
     *
     * @param items 实体列表
     * @return 响应列表
     */
    private List<AssetStandardItemResp> toRespList(List<AssetStandardItem> items) {
        List<AssetStandardItemResp> records = items.stream().map(item -> {
            AssetStandardItemResp resp = new AssetStandardItemResp();
            BeanUtil.copyProperties(item, resp);
            return resp;
        }).collect(Collectors.toList());
        fillResp(records);
        return records;
    }

    /**
     * 响应补显总入口：空集合直接返回，否则依次补分类末级名与创建/更新人姓名
     *
     * @param records 响应记录
     */
    private void fillResp(List<AssetStandardItemResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        fillCategoryNames(records);
        fillUserNames(records);
    }

    /**
     * 批量补分类：整页一次取 rel 与分类末级名（父子同挂只显示子分类，与资产档案列表同口径），
     * 逗号拼接，无分类则为空串
     *
     * @param records 响应记录（非空）
     */
    private void fillCategoryNames(List<AssetStandardItemResp> records) {
        List<Long> itemIds = records.stream().map(AssetStandardItemResp::getStandardItemId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(itemIds,
                AssetCategoryHostTypeEnum.STANDARD_ITEM.getValue());
        Map<Long, List<String>> leafNameMap = assetCategoryService.mapLeafNamesByHost(hostCategoryMap);
        for (AssetStandardItemResp record : records) {
            record.setCategoryIds(hostCategoryMap.getOrDefault(record.getStandardItemId(), new ArrayList<>()));
            record.setCategoryNames(String.join(CATEGORY_NAMES_SEPARATOR,
                    CollUtil.emptyIfNull(leafNameMap.get(record.getStandardItemId()))));
        }
    }

    /**
     * 批量补创建人/更新人姓名：整页收集id后一次查库，查不到的留 null
     *
     * @param records 响应记录（非空）
     */
    private void fillUserNames(List<AssetStandardItemResp> records) {
        Set<Long> userIds = records.stream()
                .flatMap(record -> CollUtil.toList(record.getCreateBy(), record.getUpdateBy()).stream())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = CollUtil.isEmpty(userIds)
                ? MapUtil.newHashMap() : sysUserQueryService.getUserIdNameMapByUserIds(userIds);
        for (AssetStandardItemResp record : records) {
            record.setCreateName(userNameMap.get(record.getCreateBy()));
            record.setUpdateName(userNameMap.get(record.getUpdateBy()));
        }
    }

    /**
     * 归属校验：physicalBatchDelete / enableOrDisable / updateById 都忽略租户条件，必须由应用层兜住
     *
     * @param ids 待操作id
     */
    private void checkOperableIds(List<Long> ids) {
        List<AssetStandardItem> owned = list(new LambdaQueryWrapper<AssetStandardItem>()
                .select(AssetStandardItem::getStandardItemId)
                .in(AssetStandardItem::getStandardItemId, ids)
                .eq(AssetStandardItem::getOrgId, SecurityUtil.getUser().getOrgId()));
        Set<Long> ownedIds = owned.stream().map(AssetStandardItem::getStandardItemId).collect(Collectors.toSet());
        if (!ownedIds.containsAll(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        }
    }

    /**
     * 取归属当前组织的单条标准物：id 为空抛 94020，按主键 + org 查不到抛 94001
     *
     * @param standardItemId 主键
     * @return 归属当前组织的标准物
     */
    private AssetStandardItem requireOwnedItem(Long standardItemId) {
        if (ObjectUtil.isEmpty(standardItemId)) {
            throw new ServiceException(AssetErrorCode.ASSET_STANDARD_ID_NOT_NULL);
        }
        AssetStandardItem item = getOne(new LambdaQueryWrapper<AssetStandardItem>()
                .eq(AssetStandardItem::getStandardItemId, standardItemId)
                .eq(AssetStandardItem::getOrgId, SecurityUtil.getUser().getOrgId()), false);
        if (Objects.isNull(item)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return item;
    }

    /**
     * 统计资产档案对这些标准物的引用条数（按登录人组织，逻辑删除由 MP 自动排除），count 为空记 0
     *
     * @param ids 标准物id集合
     * @return 引用条数
     */
    private int countAssetReference(List<Long> ids) {
        Long count = assetInfoMapper.selectCount(new LambdaQueryWrapper<AssetInfo>()
                .in(AssetInfo::getStandardItemId, ids)
                .eq(AssetInfo::getOrgId, SecurityUtil.getUser().getOrgId()));
        return ObjectUtil.defaultIfNull(count, 0L).intValue();
    }

    /**
     * 规格名称校验：trim 后为空抛 94021
     *
     * @param specName 入参名称
     * @return 去空格后的名称
     */
    private String requireSpecName(String specName) {
        String name = CharSequenceUtil.trim(specName);
        if (CharSequenceUtil.isEmpty(name)) {
            throw new ServiceException(AssetErrorCode.ASSET_STANDARD_NAME_NOT_NULL);
        }
        return name;
    }

    /**
     * 分类校验：空集合按 94000 拦下（即分类必填），再去 null 去重，要求全部落在登录人可见分类集（组织 + 分类授权）内，
     * 否则抛 94001
     *
     * @param categoryIds 入参分类id集合
     * @return 清洗后的分类id列表
     */
    private List<Long> requireCategoryIds(List<Long> categoryIds) {
        List<Long> ids = requireDistinctIds(categoryIds);
        if (!assetCategoryService.mapVisibleCategories(ids).keySet().containsAll(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return ids;
    }

    /**
     * 批量入参清洗：集合为空、或去掉 null 后为空，都抛 94000
     *
     * @param idList 入参id集合
     * @return 去 null、去重后的id列表
     */
    private List<Long> requireDistinctIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        List<Long> ids = idList.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        return ids;
    }

    /**
     * 规格编号取号：入参 trim 后为空即按编码规则生成，有值即按自定义号校验重复
     *
     * @param billCode       手填编号，可为空
     * @param standardItemId 标准物id（取号用）
     * @param user           登录人（取组织与租户）
     * @return 落库编号
     */
    private String generateBillCode(String billCode, Long standardItemId, SecurityUserInfo user) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ASSET_STANDARD,
                BizSourceBillTypeEnum.ASSET_STANDARD,
                standardItemId,
                CharSequenceUtil.emptyToNull(CharSequenceUtil.trim(billCode)),
                user.getOrgId(),
                user.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 可空文本落库统一成空串：MP 默认更新策略跳过 null，直接置 null 会让前端清空无效
     *
     * @param value 原值
     * @return 去空格后的非 null 值
     */
    private String blankToEmpty(String value) {
        return CharSequenceUtil.emptyIfNull(CharSequenceUtil.trim(value));
    }
}
