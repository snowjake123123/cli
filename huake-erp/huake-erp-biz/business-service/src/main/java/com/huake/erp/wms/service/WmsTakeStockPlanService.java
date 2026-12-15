package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.api.dto.StocktakeCandidatePageReqDto;
import com.huake.erp.wms.api.dto.StocktakeCandidatePageRespDto;
import com.huake.erp.wms.api.dto.SortItemDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.dao.WmsTakeStockPlanMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPlanBase;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import com.huake.erp.wms.enums.WmsCheckPlanOrderStatus;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPlanReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPlanVo;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckPlanPageVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckPlanRespVo;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 库存盘点计划业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Service
public class WmsTakeStockPlanService extends ServiceImpl<WmsTakeStockPlanMapper, WmsInventoryCheckPlanBase> {

    @Resource
    private WmsTakeStockPlanMapper planMapper;
    @Resource
    private WmsTakeStockCheckerService checkerService;
    @Resource
    private WmsTakeStockProductService productService;
    @Resource
    private WmsTakeStockBillService billService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysCodeRuleBillService codeRuleService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    /**
     * 新增盘点计划单
     *
     * @param planReq 盘点计划参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(WmsInventoryCheckPlanVo planReq) {
        if (CollUtil.isEmpty(planReq.getAddProductInfos())) {
            return BaseResult.ofFail(WmsErrorCode.CHECK_PLAN_PRODUCT_NOT_NULL);
        }
        WmsInventoryCheckPlanBase planBase = new WmsInventoryCheckPlanBase();
        // 持久化基础信息
        BeanUtils.copyProperties(planReq.getPlanBaseInfo(), planBase);
        planBase.setPlanId(IdWorker.getId());
        SecurityUserInfo user = SecurityUtil.getUser();
        planBase.setPlanCode(codeRuleService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVENTORY_CHECK_PLAN_SHEET,
                        BizSourceBillTypeEnum.INVENTORY_CHECK_PLAN, planBase.getPlanId(),
                        planBase.getPlanCode(), user.getOrgId(), user.getTenantId())));
        planBase.setPlanState(WmsCheckPlanOrderStatus.NOT_GENERATE.getVal());
        planBase.setCreateName(SecurityUtil.getUser().getRealName());
        planBase.setOrgId(SecurityUtil.getUser().getOrgId());
        planMapper.insert(planBase);
        // 处理盘点人信息
        checkerService.batchInsert(planBase.getPlanId(), planReq.getCheckerInfos());
        // 处理盘点产品信息
        productService.batchInsert(planBase.getPlanId(), planReq.getAddProductInfos());
        // 订单溯源
        orderTraceService.insert(BizSourceBillTypeEnum.INVENTORY_CHECK_PLAN, planBase.getPlanId(),
                planBase.getPlanCode(), null);

        return BaseResult.ofSuccess();
    }

    /**
     * 删除盘点计划单
     *
     * @param ids 计划单ids
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 已生成盘点单的计划单不允许删除
        Long count = planMapper.selectCount(new LambdaQueryWrapper<WmsInventoryCheckPlanBase>()
                .in(WmsInventoryCheckPlanBase::getPlanId, ids)
                .eq(WmsInventoryCheckPlanBase::getPlanState, WmsCheckPlanOrderStatus.GENERATED.getVal()));
        if (!count.equals(NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(WmsErrorCode.SELECT_ORDER_CANNOT_DELETE);
        }
        planMapper.deleteByIds(ids);
        // 删除盘点人信息
        checkerService.getBaseMapper().delete(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                .in(WmsInventoryCheckerRelation::getPlanId, ids));
        //删除溯源记录
        orderTraceService.delete(ids);
        // 删除相关联产品信息
        productService.getBaseMapper().delete(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                .in(WmsInventoryCheckProduct::getPlanId, ids));
        return BaseResult.ofSuccess();
    }

    /**
     * 修改盘点计划单
     *
     * @param id      计划单id
     * @param planReq 修改后计划单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, WmsInventoryCheckPlanVo planReq) {
        WmsInventoryCheckPlanBase planBase = planMapper.selectById(id);
        if (ObjectUtil.isNull(planBase) || WmsCheckPlanOrderStatus.GENERATED.getVal().equals(planBase.getPlanState())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_ORDER_CANNOT_EDIT);
        }
        // 编辑后至少保留一个 SKU：最终产品集合 = 现有产品 - 删除产品 + 新增产品
        Long remainingCount = productService.getBaseMapper().selectCount(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                .eq(WmsInventoryCheckProduct::getPlanId, id)
                .notIn(CollUtil.isNotEmpty(planReq.getDelProductIds()), WmsInventoryCheckProduct::getId, planReq.getDelProductIds()));
        if (remainingCount.equals(NumberConstants.LONG_ZERO) && CollUtil.isEmpty(planReq.getAddProductInfos())) {
            return BaseResult.ofFail(WmsErrorCode.CHECK_PLAN_PRODUCT_NOT_NULL);
        }
        // 处理盘点人信息
        checkerService.getBaseMapper().delete(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                .eq(WmsInventoryCheckerRelation::getPlanId, id));
        checkerService.batchInsert(id, planReq.getCheckerInfos());
        // 处理盘点产品信息
        if (CollUtil.isNotEmpty(planReq.getDelProductIds())) {
            productService.removeBatchByIds(planReq.getDelProductIds());
        }
        productService.batchInsert(id, planReq.getAddProductInfos());
        // 处理计划单基础信息
        BeanUtils.copyProperties(planReq.getPlanBaseInfo(), planBase);
        updateById(planBase);
        return BaseResult.ofSuccess();
    }

    /**
     * 分页查询库存盘点计划单列表
     *
     * @param reqVo 查询参数
     * @return 库存盘点计划单列表
     */
    public BaseResult<Page<WmsInventoryCheckPlanPageVo>> findList(WmsInventoryCheckPlanReqVo reqVo) {
        Page<WmsInventoryCheckPlanPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<WmsInventoryCheckPlanPageVo> iPage = planMapper.findList(page, reqVo);

        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据id查询详情
     *
     * @param id 计划单id
     * @return 计划单详情
     */
    public BaseResult<WmsInventoryCheckPlanRespVo> findById(Long id) {
        WmsInventoryCheckPlanBase planBase = planMapper.selectById(id);
        // 单据属于其它组织时按无数据处理
        if (ObjectUtil.isNull(planBase) || !Objects.equals(planBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        // 获取盘点人信息
        List<WmsInventoryCheckerRelation> checkerInfos = checkerService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                        .eq(WmsInventoryCheckerRelation::getPlanId, id));
        // 获取盘点产品信息
        List<WmsInventoryCheckProduct> productInfos = productService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                        .eq(WmsInventoryCheckProduct::getPlanId, id));
        // 构建响应对象
        WmsInventoryCheckPlanRespVo result = new WmsInventoryCheckPlanRespVo();
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(planBase),
                WmsInventoryCheckPlanBase::getWarehouseId, WmsInventoryCheckPlanBase::setWarehouseName);
        result.setCheckPlanBase(planBase);
        result.setCheckerInfos(checkerInfos);
        result.setProductInfos(productInfos);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id 计划单id
     * @return 产品列表
     */
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByPlanId(Long id, PageVO pageVO) {
        Page<WmsCheckProductPageRespVo> iPage = productService.findPdsByPlanId(id, pageVO);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 计划单生成盘点单
     *
     * @param id 计划单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> generate(Long id) {
        WmsInventoryCheckPlanBase planBase = planMapper.selectById(id);
        if (ObjectUtil.isNull(planBase) || planBase.getPlanState().equals(WmsCheckPlanOrderStatus.GENERATED.getVal())) {
            return BaseResult.ofFail(WmsErrorCode.GENERATE_FAILED);
        }
        WmsInventoryCheckBillBase checkBillBase = new WmsInventoryCheckBillBase();
        BeanUtils.copyProperties(planBase, checkBillBase);
        checkBillBase.setCheckerName(checkerService.jointCheckNameByPlanId(id));
        checkBillBase.setSourceOrderId(id);
        checkBillBase.setSourceOrderCode(planBase.getPlanCode());
        checkBillBase.setSourceOrderBy(planBase.getCreateName());
        SecurityUserInfo user = SecurityUtil.getUser();
        checkBillBase.setCreateName(user.getRealName());
        checkBillBase.setOrgId(user.getOrgId());
        BaseResult<Object> result = billService.generate(checkBillBase);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(WmsErrorCode.GENERATE_FAILED);
        }
        // 生成盘点单成功，更改状态
        planBase.setPlanState(WmsCheckPlanOrderStatus.GENERATED.getVal());
        planMapper.updateById(planBase);
        return result;
    }

    /**
     * 根据仓库id获取该仓库所有产品信息（全盘：不分页，聚合候选分页 Remote 全量）
     *
     * @param id 仓库id
     * @return 产品信息
     */
    public BaseResult<List<WmsCheckProductPageRespVo>> findPdsByWarehouseId(Long id) {
        Long billCount = verifyBillTakeStockStatus(id);
        if (!billCount.equals(NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(WmsErrorCode.SELECT_WAREHOUSE_TAKE_STOCK);
        }
        // 全盘场景保持全量语义：ERP 循环分页聚合候选 Remote（每页最大 200）
        int pageNum = NumberConstants.ONE;
        Page<WmsCheckProductPageRespVo> page = pageStocktakeCandidates(id, pageNum, NumberConstants.TWO_HUNDRED, null, null);
        List<WmsCheckProductPageRespVo> allRecords = new ArrayList<>(page.getRecords());
        long total = page.getTotal();
        while ((long) pageNum * NumberConstants.TWO_HUNDRED < total) {
            pageNum = pageNum + 1;
            page = pageStocktakeCandidates(id, pageNum, NumberConstants.TWO_HUNDRED, null, null);
            allRecords.addAll(page.getRecords());
        }
        return BaseResult.ofSuccess(allRecords);
    }

    /**
     * 根据仓库id获取该仓库所有产品信息（分页候选）
     *
     * @param id     仓库id
     * @param pageVO 分页参数
     * @return 产品信息
     */
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByWarehouseId(Long id, PageVO pageVO) {
        Long billCount = verifyBillTakeStockStatus(id);
        if (!billCount.equals(NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(WmsErrorCode.SELECT_WAREHOUSE_TAKE_STOCK);
        }
        return BaseResult.ofSuccess(pageStocktakeCandidates(id, pageVO.getPageNum(), pageVO.getPageSize(),
                pageVO.getKeyword(), pageVO.getSorts()));
    }

    /**
     * 调用 WMS 候选分页接口并按旧前端字段名组装盘点候选产品
     *
     * @param warehouseId 仓库id
     * @param pageNum     页码
     * @param pageSize    页大小
     * @param keyword     关键词
     * @param sorts       排序参数
     * @return 候选产品分页
     */
    private Page<WmsCheckProductPageRespVo> pageStocktakeCandidates(Long warehouseId, Integer pageNum,
                                                                    Integer pageSize, String keyword,
                                                                    List<SortVO> sorts) {
        StocktakeCandidatePageReqDto request = new StocktakeCandidatePageReqDto();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        request.setWarehouseId(warehouseId);
        request.setPageNum(pageNum.longValue());
        request.setPageSize(pageSize.longValue());
        request.setKeyword(keyword);
        if (CollUtil.isNotEmpty(sorts)) {
            List<SortItemDto> sortItems = sorts.stream().map(s -> {
                SortItemDto item = new SortItemDto();
                item.setSortKey(s.getSortKey());
                item.setSortValue(s.getSortValue());
                return item;
            }).collect(Collectors.toList());
            request.setSorts(sortItems);
        }
        BaseResult<Page<StocktakeCandidatePageRespDto>> remoteResult =
                remoteWmsQueryService.stocktakeCandidatePage(request);
        if (remoteResult == null || !remoteResult.isSuccess()) {
            throw new ServiceException(Objects.isNull(remoteResult) ? WmsErrorCode.SELECT_WAREHOUSE_TAKE_STOCK
                    : remoteResult.errorCode());
        }
        Page<StocktakeCandidatePageRespDto> remotePage = remoteResult.getData();
        Page<WmsCheckProductPageRespVo> resultPage = new Page<>(pageNum, pageSize, remotePage.getTotal());
        List<WmsCheckProductPageRespVo> records = remotePage.getRecords().stream().map(this::convertCandidate)
                .collect(Collectors.toList());
        resultPage.setRecords(records);
        return resultPage;
    }

    /**
     * 候选 Remote 记录转换为旧前端字段名，主图由 ERP 补充
     *
     * @param remote 候选记录
     * @return 盘点候选产品
     */
    private WmsCheckProductPageRespVo convertCandidate(StocktakeCandidatePageRespDto remote) {
        WmsCheckProductPageRespVo vo = new WmsCheckProductPageRespVo();
        vo.setPdId(remote.getPdId());
        vo.setSkuPdId(remote.getSkuPdId());
        vo.setPdCode(remote.getProductCode());
        vo.setSkuPdCode(remote.getSkuCode());
        vo.setPdCnName(remote.getProductName());
        vo.setPdCnModel(remote.getProductModel());
        vo.setSpecsCnName(remote.getProductSpecification());
        vo.setMeterUnitName(remote.getMeterUnitName());
        vo.setWarehouseId(remote.getWarehouseId());
        vo.setInventoryQty(remote.getInventoryQty());
        return vo;
    }

    /**
     * 校验计划单所选商品
     *
     * @param warehouseId 仓库id
     * @param ids         产品ids
     * @return 是否可选
     */
    public BaseResult<Object> verifyTakeStockStatus(Long warehouseId, List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        List<String> productNames = billService.getBaseMapper()
                .listTakeStockProductName(warehouseId, ids, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(productNames)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFailWithArgs(WmsErrorCode.COMMODITY_IS_BEING_INVENTORIED, productNames);
    }

    /**
     * 查询仓库关联的未完成盘点操作的盘点单数
     *
     * @param id 仓库id
     * @return 仓库关联的未完成盘点操作的盘点单数
     */
    public Long verifyBillTakeStockStatus(Long id) {
        // 全盘判断该仓库是否已结束盘点
        return billService.getBaseMapper().selectCount(new LambdaQueryWrapper<WmsInventoryCheckBillBase>()
                .eq(WmsInventoryCheckBillBase::getInventoryType, NumberConstants.INTEGER_ONE)
                .in(WmsInventoryCheckBillBase::getCheckState,
                        BizOrderStatusEnum.UN_COMPLETED.getValue(),
                        BizOrderStatusEnum.EXECUTE.getValue())
                .eq(WmsInventoryCheckBillBase::getWarehouseId, id)
                .eq(WmsInventoryCheckBillBase::getOrgId, SecurityUtil.getUser().getOrgId()));
    }
}
