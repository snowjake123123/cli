package com.huake.erp.asset.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetDisposeDetailMapper;
import com.huake.erp.asset.dao.AssetDisposeOrderMapper;
import com.huake.erp.asset.dao.AssetEntryDetailMapper;
import com.huake.erp.asset.dao.AssetEntryOrderMapper;
import com.huake.erp.asset.dao.AssetEntrySnMapper;
import com.huake.erp.asset.dao.AssetInfoFinanceMapper;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.dao.AssetInfoPurchaseMapper;
import com.huake.erp.asset.dao.AssetPurchaseOrderMapper;
import com.huake.erp.asset.dao.AssetReceiveDetailMapper;
import com.huake.erp.asset.dao.AssetReceiveOrderMapper;
import com.huake.erp.asset.dao.AssetReturnDetailMapper;
import com.huake.erp.asset.dao.AssetReturnOrderMapper;
import com.huake.erp.asset.dao.AssetStandardItemMapper;
import com.huake.erp.asset.entity.AssetCategoryRel;
import com.huake.erp.asset.entity.AssetDisposeDetail;
import com.huake.erp.asset.entity.AssetDisposeOrder;
import com.huake.erp.asset.entity.AssetEntryDetail;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.entity.AssetEntrySn;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoFinance;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetInfoPurchase;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.entity.AssetReceiveDetail;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.entity.AssetReturnDetail;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetEntryTypeEnum;
import com.huake.erp.asset.enums.AssetMaintainCycleEnum;
import com.huake.erp.asset.enums.AssetOwnershipEnum;
import com.huake.erp.asset.enums.AssetSourceTypeEnum;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.asset.vo.req.AssetCategoryCheckReqVo;
import com.huake.erp.asset.vo.req.AssetInfoBaseVo;
import com.huake.erp.asset.vo.req.AssetInfoFinanceVo;
import com.huake.erp.asset.vo.req.AssetInfoMgrVo;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetInfoPurchaseVo;
import com.huake.erp.asset.vo.req.AssetInfoReqVo;
import com.huake.erp.asset.vo.resp.AssetInfoDisposeRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoEntryRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoExportVo;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetInfoPurchaseRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoReceiveRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoResp;
import com.huake.erp.asset.vo.resp.AssetInfoReturnRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoStatisticsResp;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ExcelExportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产档案 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.ASSET_IMAGE, FileObjTypeEnum.ASSET_INFO_CONTRACT})
public class AssetInfoService extends ServiceImpl<AssetInfoMapper, AssetInfo> implements IService<AssetInfo>, IFileObjService {

    private static final String CATEGORY_NAMES_SEPARATOR = ",";
    private static final String EXPORT_FILE_NAME = "资产档案";
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer STOCK_QTY_PER_ASSET = 1;
    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();
    private static final Integer PURCHASE_SOURCE_BILL_TYPE = BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER.getValue();
    private static final Set<Integer> ASSET_INFO_FILE_OBJ_TYPES = CollUtil.newHashSet(
            FileObjTypeEnum.ASSET_IMAGE.getObjType(), FileObjTypeEnum.ASSET_INFO_CONTRACT.getObjType());
    private static final Integer PURCHASE_CONTRACT_OBJ_TYPE = FileObjTypeEnum.ASSET_PURCHASE_CONTRACT.getObjType();
    private static final Integer ASSET_INFO_CONTRACT_OBJ_TYPE = FileObjTypeEnum.ASSET_INFO_CONTRACT.getObjType();
    private static final List<Integer> DELETABLE_ASSET_STATUSES =
            Arrays.asList(AssetStatusEnum.IN_STOCK.getValue(), AssetStatusEnum.DISPOSED.getValue());
    private static final BigDecimal NET_VALUE_TOLERANCE = new BigDecimal("0.01");

    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetDataScopeService assetDataScopeService;
    @Resource
    private AssetFunnelNullTextService funnelNullTextService;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private AssetStandardItemMapper standardItemMapper;
    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetInfoPurchaseMapper assetInfoPurchaseMapper;
    @Resource
    private AssetInfoFinanceMapper assetInfoFinanceMapper;
    @Resource
    private AssetPurchaseOrderMapper assetPurchaseOrderMapper;
    @Resource
    private AssetEntryOrderMapper assetEntryOrderMapper;
    @Resource
    private AssetEntryDetailMapper assetEntryDetailMapper;
    @Resource
    private AssetEntrySnMapper assetEntrySnMapper;
    @Resource
    private AssetReceiveDetailMapper assetReceiveDetailMapper;
    @Resource
    private AssetReceiveOrderMapper assetReceiveOrderMapper;
    @Resource
    private AssetReturnDetailMapper assetReturnDetailMapper;
    @Resource
    private AssetReturnOrderMapper assetReturnOrderMapper;
    @Resource
    private AssetDisposeDetailMapper assetDisposeDetailMapper;
    @Resource
    private AssetDisposeOrderMapper assetDisposeOrderMapper;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private BatchGetCodeService batchGetCodeService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 档案分页（四表 join，分类与枚举名称由本方法批量装配）
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetInfoListResp>> getAssetPage(AssetInfoPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        Page<AssetInfoListResp> result = new Page<>(pageNum, pageSize);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(result);
        }
        Page<AssetInfoListResp> data = baseMapper.findAssetPage(new Page<>(pageNum, pageSize), pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 分类归属校验：领用/归还/处置单选完分类后，判断挂载分类里是否<b>全部</b>含该分类本级，前端据此决定要不要剔出明细。
     * <p>
     * 只读不落库。本级精确匹配（不展开子树）的判定与保存链路共用
     * {@link AssetCategoryService#isCategoryAttached}，不会出现「校验放行、提交被拦」的口径漂移。
     * 档案id 集合为空按「没有要剔的」返回 true——这条是切分类时的随查接口，明细可能本来就是空的。
     *
     * @param reqVo 入参（档案id集合 + 分类id）
     * @return true 全部匹配（通过），false 存在不匹配的档案（不通过）
     */
    public BaseResult<Boolean> checkCategory(AssetCategoryCheckReqVo reqVo) {
        Long categoryId = reqVo.getCategoryId();
        if (ObjectUtil.isEmpty(categoryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_ID_NOT_NULL);
        }
        List<Long> ids = CollUtil.emptyIfNull(reqVo.getAssetIdList()).stream()
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        assetCategoryService.checkCategoryAuthorized(CollUtil.toList(categoryId));
        assetDataScopeService.requireAssetInfoAll(ids);
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(ids, ASSET_HOST_TYPE);
        boolean allMatched = ids.stream()
                .allMatch(id -> assetCategoryService.isCategoryAttached(hostCategoryMap.get(id), categoryId));
        return BaseResult.ofSuccess(allMatched);
    }

    /**
     * 统计卡（与分页同一套条件，前端把列表请求体原样再发一次即可）
     *
     * @param pageVo 入参
     * @return 统计结果
     */
    public BaseResult<AssetInfoStatisticsResp> statistics(AssetInfoPageVo pageVo) {
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(zeroStatistics());
        }
        AssetInfoStatisticsResp statistics = baseMapper.statistics(pageVo);
        return BaseResult.ofSuccess(Objects.isNull(statistics) ? zeroStatistics() : statistics);
    }

    /**
     * 使用人漏斗（忽略自身已选条件，避免候选项自我缩窄）
     *
     * @param pageVo 入参
     * @return 候选使用人
     */
    public BaseResult<Page<SysUser>> funnelUseUser(AssetInfoPageVo pageVo) {
        pageVo.setUseUserIdList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelUseUser(page, pageVo);
        nullUserNamesToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 使用部门漏斗
     *
     * @param pageVo 入参
     * @return 候选使用部门
     */
    public BaseResult<Page<SysDept>> funnelUseDept(AssetInfoPageVo pageVo) {
        pageVo.setUseDeptIdList(null);
        Page<SysDept> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysDept> data = baseMapper.funnelUseDept(page, pageVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getDeptId())) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 创建人漏斗
     *
     * @param pageVo 入参
     * @return 候选创建人
     */
    public BaseResult<Page<SysUser>> funnelCreator(AssetInfoPageVo pageVo) {
        pageVo.setCreateByList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelCreator(page, pageVo);
        nullUserNamesToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 资产分类漏斗（id 即 categoryId，回传给 categoryIdList）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    public BaseResult<Page<DownListVo>> funnelCategory(AssetInfoPageVo pageVo) {
        pageVo.setCategoryIdList(null);
        Page<DownListVo> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        return BaseResult.ofSuccess(baseMapper.funnelCategory(page, pageVo));
    }

    /**
     * 存放地点漏斗（不含空值）
     *
     * @param pageVo 入参
     * @return 候选地点
     */
    public BaseResult<Page<String>> funnelLocation(AssetInfoPageVo pageVo) {
        pageVo.setLocationList(null);
        Page<String> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        return BaseResult.ofSuccess(baseMapper.funnelLocation(page, pageVo));
    }

    /**
     * 供应商漏斗（按采购信息表的供应商名称去重，未填写归到「空」这一档，回传值原样作为 supplierNameList）
     *
     * @param pageVo 入参
     * @return 候选供应商名称
     */
    public BaseResult<Page<String>> funnelSupplier(AssetInfoPageVo pageVo) {
        pageVo.setSupplierNameList(null);
        Page<String> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<String> data = baseMapper.funnelSupplier(page, pageVo);
        funnelNullTextService.nullValueToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）。
     * prepareQuery 短路时返回的就是这个空页——records 为空、total 为 0，前端不必分两种形态处理。
     */
    private <T> Page<T> funnelPage(AssetInfoPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        return new Page<>(pageNum, pageSize);
    }

    /**
     * 未填写哨兵（id=0）的名称换成国际化后的「空」，只作用于当前页
     */
    private void nullUserNamesToI18n(List<SysUser> records) {
        Locale locale = UserLocaleContextHolder.getLocale();
        records.forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getUserId())) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
    }

    /**
     * 档案详情（四表平铺 + 分类回显 + 图片/合同附件回显）
     *
     * @param assetId 主键
     * @return 详情
     */
    public BaseResult<AssetInfoResp> getAssetDetail(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        AssetInfoResp resp = new AssetInfoResp();
        BeanUtil.copyProperties(assetInfo, resp);
        AssetInfoMgr mgr = selectMgr(assetId);
        if (Objects.nonNull(mgr)) {
            BeanUtil.copyProperties(mgr, resp);
        }
        AssetInfoPurchase purchase = selectPurchase(assetId);
        if (Objects.nonNull(purchase)) {
            BeanUtil.copyProperties(purchase, resp);
        }
        AssetInfoFinance finance = selectFinance(assetId);
        if (Objects.nonNull(finance)) {
            BeanUtil.copyProperties(finance, resp);
        }
        fillRespNames(CollUtil.toList(resp));
        fillRespFiles(resp);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 采购记录页签：只有走「采购单→入库单→建档」链路的资产有数据，手工建档/期初导入返回空数组
     *
     * @param assetId 主键
     * @return 采购记录（一物一卡，最多 1 条）
     */
    public BaseResult<List<AssetInfoPurchaseRecordResp>> purchaseRecord(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        if (ObjectUtil.isEmpty(assetInfo.getPurchaseOrderId())) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(CollUtil.emptyIfNull(baseMapper.selectPurchaseRecord(assetId, assetInfo.getOrgId())));
    }

    /**
     * 入库记录页签：由入库单建档的资产有数据，手工建档/期初导入返回空数组
     *
     * @param assetId 主键
     * @return 入库记录（一物一卡，最多 1 条）
     */
    public BaseResult<List<AssetInfoEntryRecordResp>> entryRecord(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        if (ObjectUtil.isEmpty(assetInfo.getEntryId())) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<AssetInfoEntryRecordResp> records = CollUtil.emptyIfNull(baseMapper.selectEntryRecord(assetId, assetInfo.getOrgId()));
        records.forEach(record -> record.setEntryTypeName(AssetEntryTypeEnum.getDesc(record.getEntryType())));
        return BaseResult.ofSuccess(records);
    }

    /**
     * 领用记录页签：按明细上的资产id 反查领用单，一物一卡可有多条（被领用多次）
     *
     * @param assetId 主键
     * @return 领用记录，含已归还量与实际归还日期
     */
    public BaseResult<List<AssetInfoReceiveRecordResp>> receiveRecord(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        return BaseResult.ofSuccess(CollUtil.emptyIfNull(baseMapper.selectReceiveRecord(assetId, assetInfo.getOrgId())));
    }

    /**
     * 归还记录页签：验收结果、处置方式等枚举只回 code，由前端按登录语言翻译，与列表口径一致
     *
     * @param assetId 主键
     * @return 归还记录
     */
    public BaseResult<List<AssetInfoReturnRecordResp>> returnRecord(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        return BaseResult.ofSuccess(CollUtil.emptyIfNull(baseMapper.selectReturnRecord(assetId, assetInfo.getOrgId())));
    }

    /**
     * 处置记录页签：损益额取明细落库值，金额与收款状态来自处置单头表
     *
     * @param assetId 主键
     * @return 处置记录
     */
    public BaseResult<List<AssetInfoDisposeRecordResp>> disposeRecord(Long assetId) {
        AssetInfo assetInfo = assetDataScopeService.requireAssetInfoForRead(assetId);
        return BaseResult.ofSuccess(CollUtil.emptyIfNull(baseMapper.selectDisposeRecord(assetId, assetInfo.getOrgId())));
    }

    /**
     * 导出（固定列，不读齿轮列配置）：列名与顺序严格对齐导入模板，见 {@link AssetInfoExportVo}
     * <p>
     * 无数据时：全部导出生成只有表头的空模板，勾选导出报「当前无可导出数据」
     *
     * @param pageVo   入参（与列表同一套筛选条件；带 ids 时只按 ids 取勾选行，其余筛选条件不参与）
     * @param response 响应流
     */
    public void exportAssetInfo(AssetInfoPageVo pageVo, HttpServletResponse response) {
        List<Long> selectedIds = pageVo.getIds();
        List<AssetInfoListResp> records = new ArrayList<>();
        if (prepareQuery(pageVo)) {
            // 勾选导出：prepareQuery 清掉的 ids 只在这里装回，XML 里 ids 与筛选条件是二选一，带 ids 就只按 ids 取数
            pageVo.setIds(selectedIds);
            Page<AssetInfoListResp> page = new Page<>(CommonConstants.DEFAULT_PAGE_NUM, Integer.MAX_VALUE);
            page.setSearchCount(false);
            records = baseMapper.findAssetPage(page, pageVo).getRecords();
        }
        if (CollUtil.isEmpty(records)) {
            if (CollUtil.isNotEmpty(selectedIds)) {
                throw new ServiceException(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
            }
            // 全部导出无数据：传空集合走同一个导出方法，EasyExcel 仍按 AssetInfoExportVo 的列注解写表头
            ExcelExportUtil.export(EXPORT_FILE_NAME, AssetInfoExportVo.class, new ArrayList<>(), response);
            return;
        }
        // 分类名走列表口径（末级分类自身名），与导入的分类名匹配口径一致，导出文件才能改完再导入
        fillListRecords(records);
        List<AssetInfoExportVo> exportRows = BeanUtil.copyToList(records, AssetInfoExportVo.class);
        for (int i = 0; i < exportRows.size(); i++) {
            AssetInfoListResp source = records.get(i);
            AssetInfoExportVo row = exportRows.get(i);
            row.setCategoryName(source.getCategoryNames());
            // 列表只回枚举 code 由前端按语言翻译，Excel 没有前端参与，这四列文字在这里按枚举描述补齐
            row.setOwnershipName(AssetOwnershipEnum.getDesc(source.getOwnership()));
            row.setAssetStatusName(AssetStatusEnum.getDesc(source.getAssetStatus()));
            row.setSourceTypeName(AssetSourceTypeEnum.getDesc(source.getSourceType()));
            row.setMaintainCycleName(AssetMaintainCycleEnum.getDesc(source.getMaintainCycle()));
        }
        ExcelExportUtil.export(EXPORT_FILE_NAME, AssetInfoExportVo.class, exportRows, response);
    }

    /**
     * 新增档案：资产编号可自定义或取号，标准品名取入参或标准物品名，库存数量固定 1（一物一卡）
     *
     * @param reqVo 入参
     * @return 新增后的档案
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetInfoResp> insertAssetInfo(AssetInfoReqVo reqVo) {
        AssetInfoBaseVo base = reqVo.getBase();
        AssetInfoMgrVo mgrInfo = reqVo.getMgrInfo();
        AssetInfoPurchaseVo purchaseInfo = nullToEmptyPurchase(reqVo.getPurchaseInfo());
        AssetInfoFinanceVo financeInfo = nullToEmptyFinance(reqVo.getFinanceInfo());
        String assetName = requireAssetName(base.getAssetName());
        List<Long> categoryIds = resolveCategoryIds(base.getCategoryIds());
        requireDateRange(purchaseInfo.getPurchaseDate(), mgrInfo.getEntryDate());
        requireFinanceConsistency(financeInfo);
        SecurityUserInfo user = SecurityUtil.getUser();

        Long assetId = IdWorker.getId();
        AssetStandardItem standardItem = requireStandardItem(base.getStandardItemId());
        AssetInfo assetInfo = newAssetInfo(base, assetId, assetName, standardItem, user);
        assetInfo.setBillCode(resolveBillCode(base.getBillCode(), assetId, user, null));
        assetInfo.setSpecName(resolveSpecName(base.getSpecName(), standardItem));
        assetInfo.setStockQty(STOCK_QTY_PER_ASSET);
        baseMapper.insert(assetInfo);
        saveSubRows(assetId, mgrInfo, purchaseInfo, financeInfo, user);
        categoryRelService.saveRel(assetId, ASSET_HOST_TYPE, categoryIds);
        saveAssetFiles(reqVo.getFileReq(), assetId);
        return getAssetDetail(assetId);
    }

    /**
     * 修改档案：资产编号不传或传原值则保留原号，三张子表覆盖式重建以保证「清空」生效
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateAssetInfo(AssetInfoReqVo reqVo) {
        AssetInfoBaseVo base = reqVo.getBase();
        AssetInfoMgrVo mgrInfo = reqVo.getMgrInfo();
        AssetInfoPurchaseVo purchaseInfo = nullToEmptyPurchase(reqVo.getPurchaseInfo());
        AssetInfoFinanceVo financeInfo = nullToEmptyFinance(reqVo.getFinanceInfo());
        if (ObjectUtil.isEmpty(base.getAssetId())) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_ID_NOT_NULL);
        }
        String assetName = requireAssetName(base.getAssetName());
        List<Long> categoryIds = resolveCategoryIds(base.getCategoryIds());
        requireDateRange(purchaseInfo.getPurchaseDate(), mgrInfo.getEntryDate());
        requireFinanceConsistency(financeInfo);
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetInfo existing = assetDataScopeService.requireAssetInfo(base.getAssetId());
        AssetStandardItem standardItem = requireStandardItem(base.getStandardItemId());

        AssetInfo assetInfo = newAssetInfo(base, base.getAssetId(), assetName, standardItem, user);
        assetInfo.setSpecName(resolveSpecName(base.getSpecName(), standardItem));
        String customCode = CharSequenceUtil.trim(base.getBillCode());
        assetInfo.setBillCode(CharSequenceUtil.isEmpty(customCode)
                ? existing.getBillCode()
                : resolveBillCode(customCode, base.getAssetId(), user, existing.getBillCode()));
        LambdaUpdateWrapper<AssetInfo> wrapper = new LambdaUpdateWrapper<AssetInfo>()
                .eq(AssetInfo::getAssetId, base.getAssetId())
                .set(Objects.isNull(base.getStandardItemId()), AssetInfo::getStandardItemId, null);
        int rows = baseMapper.update(assetInfo, wrapper);
        saveSubRows(base.getAssetId(), mgrInfo, purchaseInfo, financeInfo, user);
        categoryRelService.saveRel(base.getAssetId(), ASSET_HOST_TYPE, categoryIds);
        saveAssetFiles(reqVo.getFileReq(), base.getAssetId());
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 删除前置校验（前端点删除前先调，可删返回 ofSuccess，不可删返回阻断错误码）
     * <p>
     * 判定与 deleteAssetInfo 完全同一套（共用 {@link #checkDeletable}），不会出现「校验放行、删除报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     *
     * @param assetIdList 主键集合
     * @return 校验结果
     */
    public BaseResult<Object> checkDelete(List<Long> assetIdList) {
        try {
            checkDeletable(assetIdList);
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 删除档案：由采购单/入库单生成的、被领用单/归还单/处置单引用的、状态不是在库/已处置的档案禁止删除，
     * 其余物理删四表 + 分类关联 + 图片与档案合同附件关联
     * <p>
     * 前置校验接口拦不住并发（校验到删除之间别人可以提交生成该档案的入库单），这里保留同一套判定兜底。
     *
     * @param assetIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteAssetInfo(List<Long> assetIdList) {
        return BaseResult.ofSuccess(physicalDeleteAssetInfos(checkDeletable(assetIdList)));
    }

    /**
     * 删除阻断判定，命中即抛且整批一起拦（不做部分删除）：
     * 未勾选 → 记录不存在/越权/分类授权不可见 → 档案由单据生成或被领用/归还/处置单引用（args 为单号串）
     * → 资产状态不是在库/已处置
     *
     * @param assetIdList 入参主键集合
     * @return 去重后的档案id集合，供物理删除复用
     */
    private List<Long> checkDeletable(List<Long> assetIdList) {
        List<Long> ids = requireDistinctIds(assetIdList);
        requireNotReferenced(assetDataScopeService.requireAssetInfoAll(ids));
        requireStatusDeletable(ids);
        return ids;
    }

    /**
     * 物理删除档案：档案主表 + 使用管理/采购/财务三张子表 + 分类关联 + 图片与档案合同附件关联
     *
     * @param ids 已去 null、去重后的档案id集合
     * @return 档案主表删除条数，集合为空返回 0
     */
    private int physicalDeleteAssetInfos(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return NumberConstants.ZERO;
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        int rows = baseMapper.physicalDeleteByIdsAndOrg(ids, orgId);
        assetInfoMgrMapper.delete(new LambdaQueryWrapper<AssetInfoMgr>()
                .in(AssetInfoMgr::getAssetId, ids).eq(AssetInfoMgr::getOrgId, orgId));
        assetInfoPurchaseMapper.delete(new LambdaQueryWrapper<AssetInfoPurchase>()
                .in(AssetInfoPurchase::getAssetId, ids).eq(AssetInfoPurchase::getOrgId, orgId));
        assetInfoFinanceMapper.delete(new LambdaQueryWrapper<AssetInfoFinance>()
                .in(AssetInfoFinance::getAssetId, ids).eq(AssetInfoFinance::getOrgId, orgId));
        categoryRelService.removeByHost(ids, ASSET_HOST_TYPE);
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, FileObjTypeEnum.ASSET_IMAGE.getObjType());
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, ASSET_INFO_CONTRACT_OBJ_TYPE);
        return rows;
    }

    /**
     * 入库单审核通过逐件建档：asset_entry_sn 一行一件，asset_id 非空即已建档，
     * 重复回调只会取到未建档的行，天然幂等（SN 不做任何校验，无 SN 件照样建档）
     *
     * @param order 审核通过的入库单
     */
    @Transactional(rollbackFor = Exception.class)
    public void createFromEntryOrder(AssetEntryOrder order) {
        List<AssetEntrySn> snRows = assetEntrySnMapper.selectList(new LambdaQueryWrapper<AssetEntrySn>()
                .eq(AssetEntrySn::getEntryId, order.getEntryId())
                .isNull(AssetEntrySn::getAssetId)
                .eq(AssetEntrySn::getOrgId, order.getOrgId())
                .orderByAsc(AssetEntrySn::getEntryDetailId, AssetEntrySn::getSeq));
        if (CollUtil.isEmpty(snRows)) {
            return;
        }
        Map<Long, AssetEntryDetail> detailMap = mapEntryDetails(snRows, order.getOrgId());
        List<AssetEntrySn> validRows = snRows.stream()
                .filter(snRow -> Objects.nonNull(detailMap.get(snRow.getEntryDetailId()))).toList();
        if (CollUtil.isEmpty(validRows)) {
            return;
        }
        List<Long> assetIds = new ArrayList<>(validRows.size());
        for (int i = 0; i < validRows.size(); i++) {
            assetIds.add(IdWorker.getId());
        }
        Map<Long, String> billCodeMap = batchAssetBillCodes(assetIds, order.getOrgId(), order.getTenantId());
        AssetPurchaseOrder purchase = selectSourcePurchase(order);
        Integer sourceType = sourceTypeByEntryType(order.getEntryType());
        Map<Long, List<Long>> categoryMap = mapEntryDetailCategories(detailMap.keySet(), order.getOrgId());
        String ownOrgName = entryOwnOrgName(order.getOrgId());
        List<AssetInfo> assetInfos = new ArrayList<>(validRows.size());
        List<AssetInfoMgr> mgrRows = new ArrayList<>(validRows.size());
        List<AssetInfoPurchase> purchaseRows = new ArrayList<>(validRows.size());
        List<AssetInfoFinance> financeRows = new ArrayList<>(validRows.size());
        Map<Long, List<Long>> categoryByAsset = new HashMap<>(validRows.size());
        for (int i = 0; i < validRows.size(); i++) {
            AssetEntrySn snRow = validRows.get(i);
            AssetEntryDetail detail = detailMap.get(snRow.getEntryDetailId());
            Long assetId = assetIds.get(i);
            assetInfos.add(entryAssetInfo(order, detail, assetId, billCodeMap.get(assetId)));
            mgrRows.add(entryAssetMgr(order, detail, assetId, sourceType, ownOrgName));
            purchaseRows.add(entryAssetPurchase(order, purchase, detail, snRow, assetId));
            financeRows.add(entryAssetFinance(order, detail, assetId));
            List<Long> categoryIds = categoryMap.get(detail.getEntryDetailId());
            if (CollUtil.isNotEmpty(categoryIds)) {
                categoryByAsset.put(assetId, categoryIds);
            }
        }
        fillUnassignedCategory(categoryByAsset, assetIds, order.getOrgId());
        baseMapper.insertBatchSomeColumn(assetInfos);
        assetInfoMgrMapper.insertBatchSomeColumn(mgrRows);
        assetInfoPurchaseMapper.insertBatchSomeColumn(purchaseRows);
        assetInfoFinanceMapper.insertBatchSomeColumn(financeRows);
        categoryRelService.saveRelBatch(categoryByAsset, ASSET_HOST_TYPE, order.getOrgId(), order.getTenantId());
        copyPurchaseContractFiles(purchase, assetIds, order);
        for (int i = 0; i < validRows.size(); i++) {
            backfillSnAssetId(validRows.get(i).getId(), assetIds.get(i));
        }
    }

    /**
     * 附件框架回调：按档案id组装本组织下的「档案id + 资产编号」集合，ids 为空返回空集合
     *
     * @param ids 档案id集合
     * @return objId -> 资产编号集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<AssetInfo> assetInfos = list(new LambdaQueryWrapper<AssetInfo>()
                .select(AssetInfo::getAssetId, AssetInfo::getBillCode)
                .in(AssetInfo::getAssetId, ids)
                .eq(AssetInfo::getOrgId, SecurityUtil.getUser().getOrgId()));
        for (AssetInfo assetInfo : assetInfos) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(assetInfo.getAssetId());
            model.setCode(assetInfo.getBillCode());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 列表/统计/漏斗的统一前置：org 锚定登录人、左树展开、分类授权可见集
     * （档案不走角色数据权限，可见性 = 组织 + 分类授权；排序也不在此处，
     * 入参用 PageVO 的 sorts，由 XML 的 assetOrderBy 片段把 sortKey 映射成列名）
     *
     * @param pageVo 入参（原地写入后端注入字段）
     * @return false 表示条件已确定查不到数据，调用方直接返回空结果
     */
    private boolean prepareQuery(AssetInfoPageVo pageVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pageVo.setOrgId(user.getOrgId());
        // ids 只对导出生效（exportAssetInfo 在本方法返回后装回），列表/统计卡/漏斗传了也一律忽略
        pageVo.setIds(null);
        if (Objects.nonNull(pageVo.getEndDate())) {
            pageVo.setEndDate(DateUtil.endOfDay(pageVo.getEndDate()));
        }
        // 供应商按名称筛：界面上的「空」文案要换回 SQL 字面量，否则英文界面选「未填写」恒不命中
        pageVo.setSupplierNameList(funnelNullTextService.selectedToSqlValues(pageVo.getSupplierNameList()));
        pageVo.setTreeCategoryIds(null);
        // 与产品分页同口径：categoryId 传 0 表示左树选中「全部」，不做子树过滤（treeCategoryIds 保持 null，XML 整段不拼）
        Long categoryId = pageVo.getCategoryId();
        if (Objects.nonNull(categoryId) && !NumberConstants.LONG_ZERO.equals(categoryId)) {
            List<Long> treeIds = assetCategoryService.listSelfAndDescendantIds(categoryId);
            if (CollUtil.isEmpty(treeIds)) {
                return false;
            }
            pageVo.setTreeCategoryIds(treeIds);
        }
        // 分类授权：与产品分页同一口径，直接取授权可见分类id；总经理返回 null 表示不过滤
        List<Long> authCategoryIds = assetCategoryService.authorizedCategoryIds();
        pageVo.setFilterByCategoryAuth(Objects.nonNull(authCategoryIds));
        pageVo.setAuthCategoryIds(CollUtil.defaultIfEmpty(authCategoryIds,
                CollUtil.toList(CommonConstants.SYSTEM_REDUNDANCY)));
        return true;
    }

    /**
     * 列表记录批量装配：分类id集合与分类名称、首个末级分类（供单据明细带出）、创建人姓名（records 为空直接返回）。
     * 分类名只显示末级分类自身名（父子同挂时父级不展示，与产品 SPU 列表一致），导入按同一口径匹配分类名。
     * 权属/状态/来源只回 code，文案由前端翻译，导出那几列名称在 exportAssetInfo 里按枚举描述填
     *
     * @param records 列表行
     */
    private void fillListRecords(List<AssetInfoListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> assetIds = records.stream().map(AssetInfoListResp::getAssetId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE);
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(hostCategoryMap);
        Map<Long, String> categoryNameMap = assetCategoryService.mapCategorySelfNames(firstLeafMap.values());
        Map<Long, List<String>> leafNameMap = assetCategoryService.mapLeafNamesByHost(hostCategoryMap);
        Map<Long, String> userNameMap = mapUserNames(records.stream().map(AssetInfoListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetInfoListResp record : records) {
            List<Long> categoryIdList = hostCategoryMap.getOrDefault(record.getAssetId(), new ArrayList<>());
            record.setCategoryIds(categoryIdList);
            record.setCategoryNames(joinLeafCategoryNames(leafNameMap.get(record.getAssetId())));
            Long firstCategoryId = firstLeafMap.get(record.getAssetId());
            record.setFirstCategoryId(firstCategoryId);
            record.setFirstCategoryName(categoryNameMap.get(firstCategoryId));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 末级分类名称列表拼展示串（英文逗号）
     */
    private String joinLeafCategoryNames(List<String> leafNames) {
        return String.join(CATEGORY_NAMES_SEPARATOR, CollUtil.emptyIfNull(leafNames));
    }

    /**
     * 详情记录装配：只回填分类id集合、分类全路径名称与创建人姓名，枚举名称不在此装配（records 为空直接返回）
     */
    private void fillRespNames(List<AssetInfoResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> assetIds = records.stream().map(AssetInfoResp::getAssetId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE);
        Map<Long, String> pathNameMap = assetCategoryService.mapCategoryPathNames(hostCategoryMap.values().stream()
                .flatMap(Collection::stream).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, String> userNameMap = mapUserNames(records.stream().map(AssetInfoResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetInfoResp record : records) {
            List<Long> categoryIdList = hostCategoryMap.getOrDefault(record.getAssetId(), new ArrayList<>());
            record.setCategoryIds(categoryIdList);
            record.setCategoryNames(joinCategoryNames(categoryIdList, pathNameMap));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 详情附件回显：资产图片（204）与档案采购合同（207）分两组返回，前端不用再单独调附件接口
     */
    private void fillRespFiles(AssetInfoResp resp) {
        List<Long> assetIds = CollUtil.toList(resp.getAssetId());
        resp.setImageFileResps(fileRelatedSearchService.queryFileRespByObj(assetIds, FileObjTypeEnum.ASSET_IMAGE.getObjType()));
        resp.setContractFileResps(fileRelatedSearchService.queryFileRespByObj(assetIds, ASSET_INFO_CONTRACT_OBJ_TYPE));
    }

    /**
     * 分类id集合拼全路径名称串：查不到名称的过滤、去重后用英文逗号连接
     */
    private String joinCategoryNames(List<Long> categoryIds, Map<Long, String> pathNameMap) {
        return categoryIds.stream().map(pathNameMap::get).filter(CharSequenceUtil::isNotEmpty)
                .distinct().collect(Collectors.joining(CATEGORY_NAMES_SEPARATOR));
    }

    /**
     * 批量查用户姓名：先过滤 null id，过滤后为空直接返回空 Map，不发起查询
     */
    private Map<Long, String> mapUserNames(Set<Long> userIds) {
        Set<Long> notNullIds = userIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        return CollUtil.isEmpty(notNullIds) ? MapUtil.newHashMap() : sysUserQueryService.getUserIdNameMapByUserIds(notNullIds);
    }

    /**
     * 按入参组装档案主表实体：新增/修改共用；标准物id未传落 null，可空文本统一归一空串，org 锚定登录人
     */
    private AssetInfo newAssetInfo(AssetInfoBaseVo base, Long assetId, String assetName,
                                   AssetStandardItem standardItem, SecurityUserInfo user) {
        AssetInfo assetInfo = new AssetInfo();
        assetInfo.setAssetId(assetId);
        assetInfo.setAssetName(assetName);
        assetInfo.setStandardItemId(Objects.isNull(standardItem) ? null : standardItem.getStandardItemId());
        assetInfo.setSpecModel(blankToEmpty(base.getSpecModel()));
        assetInfo.setBrand(blankToEmpty(base.getBrand()));
        assetInfo.setManufacturer(blankToEmpty(base.getManufacturer()));
        assetInfo.setMeterUnitName(blankToEmpty(base.getMeterUnitName()));
        assetInfo.setRemark(blankToEmpty(base.getRemark()));
        assetInfo.setOrgId(user.getOrgId());
        return assetInfo;
    }

    /**
     * 三张子表覆盖式重建：MP 默认更新策略会跳过 null，只有重插才能让清空日期、清空单号真正落库
     *
     * @param assetId      档案id
     * @param mgrInfo      使用管理信息
     * @param purchaseInfo 采购信息
     * @param financeInfo  财务信息
     * @param user         登录人
     */
    private void saveSubRows(Long assetId, AssetInfoMgrVo mgrInfo, AssetInfoPurchaseVo purchaseInfo,
                             AssetInfoFinanceVo financeInfo, SecurityUserInfo user) {
        assetInfoMgrMapper.delete(new LambdaQueryWrapper<AssetInfoMgr>()
                .eq(AssetInfoMgr::getAssetId, assetId).eq(AssetInfoMgr::getOrgId, user.getOrgId()));
        assetInfoPurchaseMapper.delete(new LambdaQueryWrapper<AssetInfoPurchase>()
                .eq(AssetInfoPurchase::getAssetId, assetId).eq(AssetInfoPurchase::getOrgId, user.getOrgId()));
        assetInfoFinanceMapper.delete(new LambdaQueryWrapper<AssetInfoFinance>()
                .eq(AssetInfoFinance::getAssetId, assetId).eq(AssetInfoFinance::getOrgId, user.getOrgId()));
        assetInfoMgrMapper.insert(buildMgr(assetId, mgrInfo, user));
        assetInfoPurchaseMapper.insert(buildPurchase(assetId, purchaseInfo, user));
        assetInfoFinanceMapper.insert(buildFinance(assetId, financeInfo, user));
    }

    /**
     * 附件与档案同事务落库：新增时还没有 assetId，图片(204)与档案采购合同(207)只能随请求体一起提交，
     * 由通用附件框架按 objId 关联；不传 fileReq 即不动既有附件（清空由前端提交 deleteIdList 完成）
     *
     * @param fileReqList 附件入参
     * @param assetId     档案id
     */
    private void saveAssetFiles(List<BizFileReq> fileReqList, Long assetId) {
        if (CollUtil.isEmpty(fileReqList)) {
            return;
        }
        fileReqList.forEach(fileReq -> {
            if (!ASSET_INFO_FILE_OBJ_TYPES.contains(fileReq.getObjType())) {
                throw new ServiceException(AssetErrorCode.ASSET_INFO_FILE_TYPE_INVALID);
            }
        });
        sysFileService.updateFileRelated(fileReqList, assetId);
    }

    /**
     * 建档时把来源采购单的合同附件（205）复制一份挂到档案下（207）：复制的是关联行、文件本体共用，
     * 之后档案侧增删附件只动 207 的行，采购单的 205 不受影响。逐件建档会把同一批合同复制到每件档案上，
     * 组织与创建人一律锚定入库单（回调线程里的登录人是审批人）
     *
     * @param purchase 来源采购单，无源单入库为 null
     * @param assetIds 本次新建的档案id
     * @param order    来源入库单
     */
    private void copyPurchaseContractFiles(AssetPurchaseOrder purchase, List<Long> assetIds, AssetEntryOrder order) {
        if (Objects.isNull(purchase) || CollUtil.isEmpty(assetIds)) {
            return;
        }
        List<SysFileRelated> contracts = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                .eq(SysFileRelated::getObjId, purchase.getPurchaseOrderId())
                .eq(SysFileRelated::getObjType, PURCHASE_CONTRACT_OBJ_TYPE));
        if (CollUtil.isEmpty(contracts)) {
            return;
        }
        List<SysFileRelated> copies = new ArrayList<>(contracts.size() * assetIds.size());
        for (Long assetId : assetIds) {
            for (SysFileRelated contract : contracts) {
                copies.add(copyContractRelated(contract, assetId, order));
            }
        }
        sysFileRelatedService.saveBatch(copies);
    }

    /**
     * 复制出档案侧合同附件关联行：重置 relatedId、objId 指向档案、objType 换成档案合同（207），
     * 文件本体共用；org/租户/创建人锚定入库单，创建时间取当前时间
     */
    private SysFileRelated copyContractRelated(SysFileRelated source, Long assetId, AssetEntryOrder order) {
        SysFileRelated copy = new SysFileRelated();
        BeanUtil.copyProperties(source, copy);
        copy.setRelatedId(IdWorker.getId());
        copy.setObjId(assetId);
        copy.setObjType(ASSET_INFO_CONTRACT_OBJ_TYPE);
        copy.setOrgId(order.getOrgId());
        copy.setTenantId(order.getTenantId());
        copy.setCreateBy(order.getCreateBy());
        copy.setCreateTime(new Date());
        return copy;
    }

    /**
     * 按入参组装使用管理子表行：名称类文本归一空串，id/日期/数值字段原样落库，org/租户锚定登录人
     */
    private AssetInfoMgr buildMgr(Long assetId, AssetInfoMgrVo mgrInfo, SecurityUserInfo user) {
        AssetInfoMgr mgr = new AssetInfoMgr();
        mgr.setAssetId(assetId);
        mgr.setOwnership(mgrInfo.getOwnership());
        mgr.setSourceType(mgrInfo.getSourceType());
        mgr.setAssetStatus(mgrInfo.getAssetStatus());
        mgr.setOwnOrgName(blankToEmpty(mgrInfo.getOwnOrgName()));
        mgr.setOwnDeptId(mgrInfo.getOwnDeptId());
        mgr.setOwnDeptName(blankToEmpty(mgrInfo.getOwnDeptName()));
        mgr.setUseUserId(mgrInfo.getUseUserId());
        mgr.setUseUserName(blankToEmpty(mgrInfo.getUseUserName()));
        mgr.setUseDeptId(mgrInfo.getUseDeptId());
        mgr.setUseDeptName(blankToEmpty(mgrInfo.getUseDeptName()));
        mgr.setReceiveUserId(mgrInfo.getReceiveUserId());
        mgr.setReceiveUserName(blankToEmpty(mgrInfo.getReceiveUserName()));
        mgr.setReceiveDeptId(mgrInfo.getReceiveDeptId());
        mgr.setReceiveDeptName(blankToEmpty(mgrInfo.getReceiveDeptName()));
        mgr.setLocation(blankToEmpty(mgrInfo.getLocation()));
        mgr.setReceiveDate(mgrInfo.getReceiveDate());
        mgr.setExpectReturnDate(mgrInfo.getExpectReturnDate());
        mgr.setExpectIdleDate(mgrInfo.getExpectIdleDate());
        mgr.setUseYears(mgrInfo.getUseYears());
        mgr.setIdleReason(blankToEmpty(mgrInfo.getIdleReason()));
        mgr.setEntryDate(mgrInfo.getEntryDate());
        mgr.setMaintainCycle(mgrInfo.getMaintainCycle());
        mgr.setAnnualCheckDate(blankToEmpty(mgrInfo.getAnnualCheckDate()));
        mgr.setInsured(mgrInfo.getInsured());
        mgr.setInsuranceNo(blankToEmpty(mgrInfo.getInsuranceNo()));
        mgr.setOrgId(user.getOrgId());
        mgr.setTenantId(user.getTenantId());
        return mgr;
    }

    /**
     * 按入参组装采购子表行：SN 去空格后空串转 null，其余文本归一空串，org/租户锚定登录人
     */
    private AssetInfoPurchase buildPurchase(Long assetId, AssetInfoPurchaseVo purchaseInfo, SecurityUserInfo user) {
        AssetInfoPurchase purchase = new AssetInfoPurchase();
        purchase.setAssetId(assetId);
        purchase.setPurchaseUserId(purchaseInfo.getPurchaseUserId());
        purchase.setPurchaseUserName(blankToEmpty(purchaseInfo.getPurchaseUserName()));
        purchase.setPurchaseDeptId(purchaseInfo.getPurchaseDeptId());
        purchase.setPurchaseDeptName(blankToEmpty(purchaseInfo.getPurchaseDeptName()));
        purchase.setSupplierId(purchaseInfo.getSupplierId());
        purchase.setSupplierName(blankToEmpty(purchaseInfo.getSupplierName()));
        purchase.setContactName(blankToEmpty(purchaseInfo.getContactName()));
        purchase.setContactPhone(blankToEmpty(purchaseInfo.getContactPhone()));
        purchase.setPurchaseChannel(purchaseInfo.getPurchaseChannel());
        purchase.setPurchaseMethod(purchaseInfo.getPurchaseMethod());
        purchase.setPurchasePrice(purchaseInfo.getPurchasePrice());
        purchase.setSn(trimToNull(purchaseInfo.getSn()));
        purchase.setFactoryDate(purchaseInfo.getFactoryDate());
        purchase.setPurchaseDate(purchaseInfo.getPurchaseDate());
        purchase.setOrgId(user.getOrgId());
        purchase.setTenantId(user.getTenantId());
        return purchase;
    }

    /**
     * 按入参组装财务子表行：原值/折旧/残值直接落库，org/租户锚定登录人
     */
    private AssetInfoFinance buildFinance(Long assetId, AssetInfoFinanceVo financeInfo, SecurityUserInfo user) {
        AssetInfoFinance finance = new AssetInfoFinance();
        finance.setAssetId(assetId);
        finance.setOriginalValue(financeInfo.getOriginalValue());
        finance.setDepreciation(financeInfo.getDepreciation());
        finance.setNetValue(financeInfo.getNetValue());
        finance.setResidualValue(financeInfo.getResidualValue());
        finance.setOrgId(user.getOrgId());
        finance.setTenantId(user.getTenantId());
        return finance;
    }

    /**
     * 按档案id查本组织的使用管理子表行，无行返回 null
     */
    private AssetInfoMgr selectMgr(Long assetId) {
        return assetInfoMgrMapper.selectOne(new LambdaQueryWrapper<AssetInfoMgr>()
                .eq(AssetInfoMgr::getAssetId, assetId)
                .eq(AssetInfoMgr::getOrgId, SecurityUtil.getUser().getOrgId()), false);
    }

    /**
     * 按档案id查本组织的采购子表行，无行返回 null
     */
    private AssetInfoPurchase selectPurchase(Long assetId) {
        return assetInfoPurchaseMapper.selectOne(new LambdaQueryWrapper<AssetInfoPurchase>()
                .eq(AssetInfoPurchase::getAssetId, assetId)
                .eq(AssetInfoPurchase::getOrgId, SecurityUtil.getUser().getOrgId()), false);
    }

    /**
     * 按档案id查本组织的财务子表行，无行返回 null
     */
    private AssetInfoFinance selectFinance(Long assetId) {
        return assetInfoFinanceMapper.selectOne(new LambdaQueryWrapper<AssetInfoFinance>()
                .eq(AssetInfoFinance::getAssetId, assetId)
                .eq(AssetInfoFinance::getOrgId, SecurityUtil.getUser().getOrgId()), false);
    }

    /**
     * 删除状态校验：资产状态存在使用管理子表（asset_info_mgr.asset_status），
     * 不在「在库、已处置」白名单内即抛，整批一起拦（不做部分删除）
     */
    private void requireStatusDeletable(List<Long> assetIds) {
        long blocked = assetInfoMgrMapper.selectCount(new LambdaQueryWrapper<AssetInfoMgr>()
                .in(AssetInfoMgr::getAssetId, assetIds)
                .eq(AssetInfoMgr::getOrgId, SecurityUtil.getUser().getOrgId())
                .notIn(AssetInfoMgr::getAssetStatus, DELETABLE_ASSET_STATUSES));
        if (blocked > 0) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 删除引用校验，命中任一即抛 ASSET_INFO_REFERENCED 且整批一起拦（不做部分删除）：
     * ① 带来源采购单id/入库单id/入库明细id的档案（即由单据生成的）；
     * ② 被领用单/归还单/处置单任一明细引用的档案（不看单据流程状态，暂存中的单据也算引用，
     * 单据删除后明细随之删除、档案恢复可删）。
     * 提示文案汇总所有相关单号，一个单号都查不到时退化为拼档案id
     */
    private void requireNotReferenced(List<AssetInfo> assets) {
        List<AssetInfo> generated = assets.stream()
                .filter(asset -> ObjectUtil.isNotEmpty(asset.getPurchaseOrderId())
                        || ObjectUtil.isNotEmpty(asset.getEntryId())
                        || ObjectUtil.isNotEmpty(asset.getEntryDetailId()))
                .toList();
        Set<String> codes = new LinkedHashSet<>();
        List<Long> usedAssetIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(generated)) {
            collectSourceBillCodes(generated, codes);
        }
        collectUsageBillCodes(distinctIds(assets.stream().map(AssetInfo::getAssetId).toList()), codes, usedAssetIds);
        if (CollUtil.isEmpty(codes) && CollUtil.isEmpty(usedAssetIds)) {
            return;
        }
        if (CollUtil.isEmpty(codes)) {
            List<Long> blockingIds = new ArrayList<>(generated.stream().map(AssetInfo::getAssetId).toList());
            blockingIds.addAll(usedAssetIds);
            blockingIds.stream().distinct().forEach(assetId -> codes.add(String.valueOf(assetId)));
        }
        throw new ServiceException(AssetErrorCode.ASSET_INFO_REFERENCED, String.join(CATEGORY_NAMES_SEPARATOR, codes));
    }

    /**
     * 汇总提示用来源单号：按当前组织取档案来源采购单与入库单单号（入库明细id 会反查其所属入库单），去重保序
     */
    private void collectSourceBillCodes(List<AssetInfo> referenced, Set<String> codes) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<Long> purchaseIds = distinctIds(referenced.stream().map(AssetInfo::getPurchaseOrderId).toList());
        if (CollUtil.isNotEmpty(purchaseIds)) {
            assetPurchaseOrderMapper.selectList(new LambdaQueryWrapper<AssetPurchaseOrder>()
                            .select(AssetPurchaseOrder::getBillCode)
                            .in(AssetPurchaseOrder::getPurchaseOrderId, purchaseIds)
                            .eq(AssetPurchaseOrder::getOrgId, orgId))
                    .forEach(order -> codes.add(order.getBillCode()));
        }
        List<Long> entryIds = distinctIds(referenced.stream().map(AssetInfo::getEntryId).toList());
        List<Long> entryDetailIds = distinctIds(referenced.stream().map(AssetInfo::getEntryDetailId).toList());
        if (CollUtil.isNotEmpty(entryDetailIds)) {
            assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                            .select(AssetEntryDetail::getEntryId)
                            .in(AssetEntryDetail::getEntryDetailId, entryDetailIds)
                            .eq(AssetEntryDetail::getOrgId, orgId))
                    .forEach(detail -> {
                        if (ObjectUtil.isNotEmpty(detail.getEntryId())) {
                            entryIds.add(detail.getEntryId());
                        }
                    });
        }
        if (CollUtil.isNotEmpty(entryIds)) {
            assetEntryOrderMapper.selectList(new LambdaQueryWrapper<AssetEntryOrder>()
                            .select(AssetEntryOrder::getBillCode)
                            .in(AssetEntryOrder::getEntryId, entryIds)
                            .eq(AssetEntryOrder::getOrgId, orgId))
                    .forEach(order -> codes.add(order.getBillCode()));
        }
    }

    /**
     * 汇总提示用引用单号并回填被引用档案id：按当前组织回查领用/归还/处置明细，
     * 命中的档案id去重后追加进 usedAssetIds，三张单的单号去重保序汇入 codes
     */
    private void collectUsageBillCodes(List<Long> assetIds, Set<String> codes, List<Long> usedAssetIds) {
        if (CollUtil.isEmpty(assetIds)) {
            return;
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<AssetReceiveDetail> receiveDetails = assetReceiveDetailMapper.selectList(new LambdaQueryWrapper<AssetReceiveDetail>()
                .select(AssetReceiveDetail::getAssetId, AssetReceiveDetail::getReceiveOrderId)
                .in(AssetReceiveDetail::getAssetId, assetIds)
                .eq(AssetReceiveDetail::getOrgId, orgId));
        usedAssetIds.addAll(receiveDetails.stream().map(AssetReceiveDetail::getAssetId).distinct().toList());
        List<Long> receiveOrderIds = distinctIds(receiveDetails.stream().map(AssetReceiveDetail::getReceiveOrderId).toList());
        if (CollUtil.isNotEmpty(receiveOrderIds)) {
            assetReceiveOrderMapper.selectList(new LambdaQueryWrapper<AssetReceiveOrder>()
                            .select(AssetReceiveOrder::getBillCode)
                            .in(AssetReceiveOrder::getReceiveOrderId, receiveOrderIds)
                            .eq(AssetReceiveOrder::getOrgId, orgId))
                    .forEach(order -> codes.add(order.getBillCode()));
        }
        List<AssetReturnDetail> returnDetails = assetReturnDetailMapper.selectList(new LambdaQueryWrapper<AssetReturnDetail>()
                .select(AssetReturnDetail::getAssetId, AssetReturnDetail::getReturnOrderId)
                .in(AssetReturnDetail::getAssetId, assetIds)
                .eq(AssetReturnDetail::getOrgId, orgId));
        usedAssetIds.addAll(returnDetails.stream().map(AssetReturnDetail::getAssetId).distinct().toList());
        List<Long> returnOrderIds = distinctIds(returnDetails.stream().map(AssetReturnDetail::getReturnOrderId).toList());
        if (CollUtil.isNotEmpty(returnOrderIds)) {
            assetReturnOrderMapper.selectList(new LambdaQueryWrapper<AssetReturnOrder>()
                            .select(AssetReturnOrder::getBillCode)
                            .in(AssetReturnOrder::getReturnOrderId, returnOrderIds)
                            .eq(AssetReturnOrder::getOrgId, orgId))
                    .forEach(order -> codes.add(order.getBillCode()));
        }
        List<AssetDisposeDetail> disposeDetails = assetDisposeDetailMapper.selectList(new LambdaQueryWrapper<AssetDisposeDetail>()
                .select(AssetDisposeDetail::getAssetId, AssetDisposeDetail::getDisposeOrderId)
                .in(AssetDisposeDetail::getAssetId, assetIds)
                .eq(AssetDisposeDetail::getOrgId, orgId));
        usedAssetIds.addAll(disposeDetails.stream().map(AssetDisposeDetail::getAssetId).distinct().toList());
        List<Long> disposeOrderIds = distinctIds(disposeDetails.stream().map(AssetDisposeDetail::getDisposeOrderId).toList());
        if (CollUtil.isNotEmpty(disposeOrderIds)) {
            assetDisposeOrderMapper.selectList(new LambdaQueryWrapper<AssetDisposeOrder>()
                            .select(AssetDisposeOrder::getBillCode)
                            .in(AssetDisposeOrder::getDisposeOrderId, disposeOrderIds)
                            .eq(AssetDisposeOrder::getOrgId, orgId))
                    .forEach(order -> codes.add(order.getBillCode()));
        }
    }

    /**
     * id列表过滤 null 并去重，返回新列表（供 in 条件使用）
     */
    private List<Long> distinctIds(List<Long> idList) {
        return idList.stream().filter(ObjectUtil::isNotEmpty).distinct().collect(Collectors.toList());
    }

    /**
     * 校验并取标准物：id 为空表示不挂标准物，直接返回 null；按当前组织查不到则抛 ASSET_RECORD_NOT_EXIST
     */
    private AssetStandardItem requireStandardItem(Long standardItemId) {
        if (ObjectUtil.isEmpty(standardItemId)) {
            return null;
        }
        AssetStandardItem item = standardItemMapper.selectOne(new LambdaQueryWrapper<AssetStandardItem>()
                .eq(AssetStandardItem::getStandardItemId, standardItemId)
                .eq(AssetStandardItem::getOrgId, SecurityUtil.getUser().getOrgId()), false);
        if (Objects.isNull(item)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return item;
    }

    /**
     * 校验资产名称：trim 后为空抛 ASSET_INFO_NAME_NOT_NULL，返回去空格后的名称
     */
    private String requireAssetName(String assetName) {
        String name = CharSequenceUtil.trim(assetName);
        if (CharSequenceUtil.isEmpty(name)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_NAME_NOT_NULL);
        }
        return name;
    }

    /**
     * 档案分类归一：分类非必填，过滤 null 去重后为空则兜底到初始化「未分组」（不传、空集合、只含 null 都算没选）。
     * 兜底不做授权校验——它是系统行为而非用户选择；用户主动提交的分类仍按可见集校验。
     * 本组织连未分组都没有（初始化数据缺失）才按 ASSET_INFO_CATEGORY_NOT_NULL 阻断
     */
    private List<Long> resolveCategoryIds(List<Long> categoryIds) {
        List<Long> ids = CollUtil.emptyIfNull(categoryIds).stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(ids)) {
            assetCategoryService.checkCategoryAuthorized(ids);
            return ids;
        }
        Long unassignedId = assetCategoryService.unassignedCategoryId();
        if (ObjectUtil.isNull(unassignedId)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_CATEGORY_NOT_NULL);
        }
        return List.of(unassignedId);
    }

    /**
     * 校验日期关系：仅当采购日期与入库日期都非空时比较，采购日期晚于入库日期抛 ASSET_INFO_DATE_RANGE_INVALID
     */
    private void requireDateRange(Date purchaseDate, Date entryDate) {
        if (ObjectUtil.isAllNotEmpty(purchaseDate, entryDate) && purchaseDate.after(entryDate)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_DATE_RANGE_INVALID);
        }
    }

    /**
     * 财务金额勾稽：净值=原值-折旧（误差≤0.01）、残值≤原值。与导入同口径——只比较相关列都已填的，留空放过。
     * 净值由前端算好传入，服务端只校验不代算
     */
    private void requireFinanceConsistency(AssetInfoFinanceVo financeInfo) {
        BigDecimal originalValue = financeInfo.getOriginalValue();
        BigDecimal depreciation = financeInfo.getDepreciation();
        BigDecimal netValue = financeInfo.getNetValue();
        if (ObjectUtil.isAllNotEmpty(originalValue, depreciation, netValue)
                && netValue.subtract(originalValue.subtract(depreciation)).abs().compareTo(NET_VALUE_TOLERANCE) > 0) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_NET_VALUE_MISMATCH);
        }
        BigDecimal residualValue = financeInfo.getResidualValue();
        if (ObjectUtil.isAllNotEmpty(originalValue, residualValue) && residualValue.compareTo(originalValue) > 0) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_RESIDUAL_EXCEED);
        }
    }

    /**
     * 校验待操作id集合：入参为空或去 null 后为空都抛 ASSET_SELECT_RECORD，否则返回去 null 去重后的集合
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
     * 采购/财务两块整块不传按空对象处理：入参默认值会被显式 null 覆盖（Jackson 直接把字段置为 null），
     * 而这两块的列全部可空，缺省即全空
     */
    private AssetInfoPurchaseVo nullToEmptyPurchase(AssetInfoPurchaseVo purchaseInfo) {
        return Objects.isNull(purchaseInfo) ? new AssetInfoPurchaseVo() : purchaseInfo;
    }

    /**
     * 财务信息整块未传按空对象处理，口径同 {@link #nullToEmptyPurchase}（其注释覆盖采购/财务两块）
     */
    private AssetInfoFinanceVo nullToEmptyFinance(AssetInfoFinanceVo financeInfo) {
        return Objects.isNull(financeInfo) ? new AssetInfoFinanceVo() : financeInfo;
    }

    /**
     * 资产编号：新增留空走编码规则取号，传值即自定义并交给编码规则框架查重。
     * 一物一卡，编号是单据溯源锚点，修改时留空或传原值都由调用方短路保留现号
     *
     * @param billCode     入参编号
     * @param assetId      档案id
     * @param user         登录人
     * @param originalCode 库中现有编号，新增传空
     * @return 落库编号
     */
    private String resolveBillCode(String billCode, Long assetId, SecurityUserInfo user, String originalCode) {
        String custom = CharSequenceUtil.trim(billCode);
        // 编码规则框架的查重按编号+组织+租户统计，排不掉当前行，编辑未改号时先短路
        if (CharSequenceUtil.isNotEmpty(custom) && CharSequenceUtil.equals(custom, originalCode)) {
            return custom;
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ASSET_INFO,
                BizSourceBillTypeEnum.ASSET_INFO, assetId, CharSequenceUtil.emptyToNull(custom),
                user.getOrgId(), user.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 标准品名：前端从标准物页带出直传，未传时按标准物品名兜底，两者皆空落空串。
     * 编码规则不参与（标准品名是标准物档案上的名称，不是编号）
     *
     * @param specName     入参标准品名
     * @param standardItem 标准物（可空）
     * @return 落库标准品名
     */
    private String resolveSpecName(String specName, AssetStandardItem standardItem) {
        String custom = CharSequenceUtil.trim(specName);
        if (CharSequenceUtil.isNotEmpty(custom)) {
            return custom;
        }
        return Objects.isNull(standardItem) ? "" : CharSequenceUtil.emptyIfNull(standardItem.getSpecName());
    }

    /**
     * 全 0 统计卡：前置条件已确定查不到数据、或统计 SQL 返回 null 时给统计接口兜底返回
     */
    private AssetInfoStatisticsResp zeroStatistics() {
        AssetInfoStatisticsResp resp = new AssetInfoStatisticsResp();
        resp.setTotalValue(BigDecimal.ZERO);
        resp.setTotalNum(NumberConstants.ZERO);
        resp.setInUseNum(NumberConstants.ZERO);
        resp.setInStockNum(NumberConstants.ZERO);
        resp.setRepairNum(NumberConstants.ZERO);
        resp.setDisposedNum(NumberConstants.ZERO);
        return resp;
    }

    /**
     * 件级 SN 对应的入库明细（明细缺失的行由调用方剔除，避免造出无来源档案）
     *
     * @param snRows 未建档的件级行
     * @param orgId  单据组织
     * @return 明细id -> 明细
     */
    private Map<Long, AssetEntryDetail> mapEntryDetails(List<AssetEntrySn> snRows, Long orgId) {
        List<Long> detailIds = snRows.stream().map(AssetEntrySn::getEntryDetailId).filter(Objects::nonNull)
                .distinct().toList();
        if (CollUtil.isEmpty(detailIds)) {
            return MapUtil.newHashMap();
        }
        return assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                        .in(AssetEntryDetail::getEntryDetailId, detailIds)
                        .eq(AssetEntryDetail::getOrgId, orgId))
                .stream().collect(Collectors.toMap(AssetEntryDetail::getEntryDetailId, detail -> detail,
                        (first, second) -> first));
    }

    /**
     * 查入库明细挂的档案分类（hostType=入库明细）并按明细id分组，入参为空返回空 Map
     */
    private Map<Long, List<Long>> mapEntryDetailCategories(Collection<Long> entryDetailIds, Long orgId) {
        if (CollUtil.isEmpty(entryDetailIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetCategoryRel> relList = categoryRelService.list(new LambdaQueryWrapper<AssetCategoryRel>()
                .select(AssetCategoryRel::getHostId, AssetCategoryRel::getCategoryId)
                .in(AssetCategoryRel::getHostId, entryDetailIds)
                .eq(AssetCategoryRel::getHostType, AssetCategoryHostTypeEnum.ENTRY_DETAIL.getValue())
                .eq(AssetCategoryRel::getOrgId, orgId));
        return relList.stream().collect(Collectors.groupingBy(AssetCategoryRel::getHostId,
                Collectors.mapping(AssetCategoryRel::getCategoryId, Collectors.toList())));
    }

    /**
     * 建档分类兜底：明细没挂分类的件，档案默认归到本组织初始化「未分组」下（档案分类非必填）。
     * 与手工建档 {@link #resolveCategoryIds(List)} 同口径——兜底不做分类授权校验（系统行为而非用户选择）、
     * 只在确有未挂分类的件时才查一次未分组；本组织没有未分组（初始化数据缺失）按 ASSET_INFO_CATEGORY_NOT_NULL 阻断，
     * 审批回调跑在流程引擎事务里，抛错即审批失败回滚，不会静默漏挂
     *
     * @param categoryByAsset 已挂分类的档案 -> 分类id集合（原地补齐）
     * @param assetIds        本次建档的全部档案id
     * @param orgId           入库单所属组织（回调里登录人是审批人，兜底锚定单据组织）
     */
    private void fillUnassignedCategory(Map<Long, List<Long>> categoryByAsset, List<Long> assetIds, Long orgId) {
        List<Long> uncategorizedIds = assetIds.stream()
                .filter(assetId -> !categoryByAsset.containsKey(assetId))
                .toList();
        if (CollUtil.isEmpty(uncategorizedIds)) {
            return;
        }
        Long unassignedId = assetCategoryService.unassignedCategoryId(orgId);
        if (ObjectUtil.isNull(unassignedId)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_CATEGORY_NOT_NULL);
        }
        uncategorizedIds.forEach(assetId -> categoryByAsset.put(assetId, List.of(unassignedId)));
    }

    /**
     * 采购入库才带来源采购单id，调拨/盘盈/捐赠等无源单入库留空（档案删除引用校验据此判定）
     */
    private AssetInfo entryAssetInfo(AssetEntryOrder order, AssetEntryDetail detail, Long assetId, String billCode) {
        AssetInfo assetInfo = new AssetInfo();
        assetInfo.setAssetId(assetId);
        assetInfo.setBillCode(billCode);
        assetInfo.setAssetName(blankToEmpty(detail.getAssetName()));
        assetInfo.setStandardItemId(detail.getStandardItemId());
        assetInfo.setSpecName(blankToEmpty(detail.getSpecName()));
        assetInfo.setSpecModel(blankToEmpty(detail.getSpecModel()));
        assetInfo.setBrand("");
        assetInfo.setManufacturer("");
        assetInfo.setMeterUnitName(blankToEmpty(detail.getMeterUnitName()));
        assetInfo.setRemark("");
        boolean purchaseEntry = ObjectUtil.isNotEmpty(order.getSourceBillId())
                && ObjectUtil.equals(order.getSourceBillType(), PURCHASE_SOURCE_BILL_TYPE);
        assetInfo.setPurchaseOrderId(purchaseEntry ? order.getSourceBillId() : null);
        assetInfo.setEntryId(order.getEntryId());
        assetInfo.setEntryDetailId(detail.getEntryDetailId());
        assetInfo.setStockQty(STOCK_QTY_PER_ASSET);
        // 建档数据一律锚定入库单：回调里的登录人是审批人，用他会把档案挂到审批人的创建人名下
        assetInfo.setOrgId(order.getOrgId());
        assetInfo.setTenantId(order.getTenantId());
        assetInfo.setCreateBy(order.getCreateBy());
        assetInfo.setUpdateBy(order.getCreateBy());
        return assetInfo;
    }

    /**
     * 入库类型 → 资产来源（PRD 4.3.4①）：采购入库→采购、调拨入库→调入、盘盈入库→盘盈、捐赠入库→捐赠；
     * 入库类型无法识别时回落采购
     */
    private Integer sourceTypeByEntryType(Integer entryType) {
        AssetEntryTypeEnum entry = AssetEntryTypeEnum.parseValue(entryType);
        if (entry == null) {
            return AssetSourceTypeEnum.PURCHASE.getValue();
        }
        switch (entry) {
            case TRANSFER: return AssetSourceTypeEnum.TRANSFER_IN.getValue();
            case STOCK_GAIN: return AssetSourceTypeEnum.INVENTORY_PROFIT.getValue();
            case DONATION: return AssetSourceTypeEnum.DONATION.getValue();
            default: return AssetSourceTypeEnum.PURCHASE.getValue();
        }
    }

    /**
     * 建档即在库、未领用，故只写权属/来源/状态/归属组织/存放地点/入库日期，使用人与领用信息后续由领用单维护
     */
    private AssetInfoMgr entryAssetMgr(AssetEntryOrder order, AssetEntryDetail detail, Long assetId,
                                       Integer sourceType, String ownOrgName) {
        AssetInfoMgr mgr = new AssetInfoMgr();
        mgr.setAssetId(assetId);
        mgr.setOwnership(AssetOwnershipEnum.SELF.getValue());
        mgr.setSourceType(sourceType);
        mgr.setAssetStatus(AssetStatusEnum.IN_STOCK.getValue());
        mgr.setOwnOrgName(ownOrgName);
        mgr.setLocation(blankToEmpty(detail.getLocation()));
        mgr.setEntryDate(ObjectUtil.defaultIfNull(order.getEntryDate(), order.getBillDate()));
        mgr.setOrgId(order.getOrgId());
        mgr.setTenantId(order.getTenantId());
        return mgr;
    }

    /**
     * 归属组织名称取入库单所属组织的组织名（建档锚定单据，回调线程里的登录人是审批人，不能代表档案归属），查不到组织落空串
     */
    private String entryOwnOrgName(Long orgId) {
        SysOrganization organization = sysOrganizationService.getById(orgId);
        return organization == null ? CharSequenceUtil.EMPTY : blankToEmpty(organization.getOrgName());
    }

    /**
     * 供应商与联系人整块取源采购单快照，无源采购单才留入库单的值；采购单供应商未填即覆盖成空，不拿入库单补。
     * 采购员/渠道/方式只有源采购单才能带出，采购员按采购单制单人记（入库单与采购单都无独立「采购人」列）
     */
    private AssetInfoPurchase entryAssetPurchase(AssetEntryOrder order, AssetPurchaseOrder purchase,
                                                 AssetEntryDetail detail, AssetEntrySn snRow, Long assetId) {
        AssetInfoPurchase row = new AssetInfoPurchase();
        row.setAssetId(assetId);
        row.setSupplierId(order.getSupplierId());
        row.setSupplierName(blankToEmpty(order.getSupplierName()));
        row.setContactName(blankToEmpty(order.getContactName()));
        row.setContactPhone(blankToEmpty(order.getContactPhone()));
        row.setPurchasePrice(detail.getPrice());
        row.setSn(trimToNull(snRow.getSn()));
        row.setPurchaseDate(order.getPurchaseDate());
        if (Objects.nonNull(purchase)) {
            row.setSupplierId(purchase.getSupplierId());
            row.setSupplierName(blankToEmpty(purchase.getSupplierName()));
            row.setContactName(blankToEmpty(purchase.getContactName()));
            row.setContactPhone(blankToEmpty(purchase.getContactPhone()));
            row.setPurchaseUserId(purchase.getPreparedBy());
            row.setPurchaseUserName(blankToEmpty(purchase.getPreparedName()));
            row.setPurchaseDeptId(purchase.getPreparedDeptId());
            row.setPurchaseDeptName(blankToEmpty(purchase.getPreparedDeptName()));
            row.setPurchaseChannel(purchase.getPurchaseChannel());
            row.setPurchaseMethod(purchase.getPurchaseMethod());
        }
        row.setOrgId(order.getOrgId());
        row.setTenantId(order.getTenantId());
        return row;
    }

    /**
     * 原值默认取入库单价（PRD：建档时作为原值默认值），折旧、净值与残值留空由财务维护
     */
    private AssetInfoFinance entryAssetFinance(AssetEntryOrder order, AssetEntryDetail detail, Long assetId) {
        AssetInfoFinance finance = new AssetInfoFinance();
        finance.setAssetId(assetId);
        finance.setOriginalValue(detail.getPrice());
        finance.setOrgId(order.getOrgId());
        finance.setTenantId(order.getTenantId());
        return finance;
    }

    /**
     * 查入库单的来源采购单：无源单入库（来源单id为空）返回 null，按单据组织查不到采购单同样返回 null
     */
    private AssetPurchaseOrder selectSourcePurchase(AssetEntryOrder order) {
        if (ObjectUtil.isEmpty(order.getSourceBillId())) {
            return null;
        }
        return assetPurchaseOrderMapper.selectOne(new LambdaQueryWrapper<AssetPurchaseOrder>()
                .eq(AssetPurchaseOrder::getPurchaseOrderId, order.getSourceBillId())
                .eq(AssetPurchaseOrder::getOrgId, order.getOrgId()), false);
    }

    /**
     * 批量取资产编号：逐条 getCodeAndValidRepeat 会把编码规则的流水锁打满
     *
     * @param assetIds 本次新建的档案id
     * @param orgId    组织
     * @param tenantId 租户
     * @return 档案id -> 资产编号
     */
    public Map<Long, String> batchAssetBillCodes(List<Long> assetIds, Long orgId, Long tenantId) {
        Set<BizBillIdAndBillCode> bills = new LinkedHashSet<>(assetIds.size());
        assetIds.stream().sorted().forEach(assetId -> {
            BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
            bill.setBillId(assetId);
            bills.add(bill);
        });
        BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.ASSET_INFO,
                BizSourceBillTypeEnum.ASSET_INFO, orgId, tenantId, bills);
        return batchGetCodeService.batchGetCodeThenValidRepeat(paramVo).stream().collect(Collectors.toMap(
                BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode, (first, second) -> first));
    }

    /**
     * 回填幂等标记：asset_id 非空即已建档，回调重放时不再取到该行
     *
     * @param snRowId 件级行id
     * @param assetId 档案id
     */
    private void backfillSnAssetId(Long snRowId, Long assetId) {
        assetEntrySnMapper.update(null, new LambdaUpdateWrapper<AssetEntrySn>()
                .set(AssetEntrySn::getAssetId, assetId)
                .eq(AssetEntrySn::getId, snRowId));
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

    /**
     * SN 空串一律转 NULL，避免「无SN」与「未填」在库里区分不出来（SN 不做任何唯一性校验）
     *
     * @param value 原值
     * @return 去空格后的非空值或 null
     */
    private String trimToNull(String value) {
        return CharSequenceUtil.trimToNull(value);
    }
}
