package com.huake.erp.business.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.wms.ProductionMaterialReservationRemoteService;
import com.huake.erp.business.util.BizProductionBaseImportValidUtil;
import com.huake.erp.business.util.BizProductionProductImportValidUtil;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizProductionBaseImportVo;
import com.huake.erp.business.vo.req.BizProductionMaterialUpdateVo;
import com.huake.erp.business.vo.req.BizProductionOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderBaseUpdateVo;
import com.huake.erp.business.vo.req.BizProductionOrderBatchEditReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderPageReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderProductUpdateVo;
import com.huake.erp.business.vo.req.BizProductionOrderUpdateVo;
import com.huake.erp.business.vo.req.BizProductionProductImportVo;
import com.huake.erp.business.vo.resp.BizProductionInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.business.vo.resp.BizProductionOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizProductionOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizProductionOrderDetailRespVo;
import com.huake.erp.business.vo.resp.trace.BizProductionEntryTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.vo.resp.FileFunnelVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.RequisitionAllocationQueryService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


/**
 * 生产任务单-基础信息(BizProductionOrderBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-04
 */

@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.PRODUCTION_TASK_SHEET, dataCode = "saleQuotation")
@FileObjTypeData(objType = {FileObjTypeEnum.PRODUCTION_FOLLOW_UP_ATTACHMENT})
public class BizProductionOrderBaseService extends ServiceImpl<BizProductionOrderBaseMapper, BizProductionOrderBase>
        implements IBizPrintService, IFileObjService {

    @Resource
    private BizProductionOrderProductService bizProductionOrderProductService;
    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizProductionBaseImportValidUtil productionBaseImportValidUtil;
    @Resource
    private BizProductionProductImportValidUtil productionProductImportValidUtil;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizValidService validService;
    @Resource
    private BizCommonCheckUtils commonEditCheckUtils;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private ProductionMaterialReservationRemoteService productionMaterialReservationRemoteService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private RequisitionAllocationQueryService requisitionAllocationQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private BizDownstreamOrderGuardService downstreamOrderGuardService;
    @Resource
    private I18nConverter i18nConverter;
    private static boolean sourceTypeCheck(List<BizProductionBaseImportVo> dataList, StringBuilder msg) {
        List<String> orderTypeNames = dataList.stream().map(BizProductionBaseImportVo::getSourceOrderTypeName).toList();
        List<String> errorTypeList = new ArrayList<>();
        for (String orderTypeName : orderTypeNames) {
            if (ObjectUtil.notEqual(orderTypeName, BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc())
                    && ObjectUtil.notEqual(orderTypeName, BizSourceBillTypeEnum.EXPORT_ORDER.getDesc())) {
                errorTypeList.add(orderTypeName);
            }
        }
        if (CollUtil.isNotEmpty(errorTypeList)) {
            String errorNameStr = CharSequenceUtil.join(",", errorTypeList);
            throw new ServiceException(BusinessCenterErrorCode.UNRECOGNIZED_SOURCE_DOCUMENT_TYPE, errorNameStr);
        }
        return false;
    }

    private static boolean checkCreateUser(List<SysUser> sysUsers, List<String> createUserCodes, StringBuilder msg) {
        List<String> existentUserCodes = sysUsers.stream().map(SysUser::getUserCode).toList();
        Collection<String> nonexistentUserCodes = CollUtil.subtract(createUserCodes, existentUserCodes);
        if (CollUtil.isNotEmpty(nonexistentUserCodes)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentUserCodes);
            throw new ServiceException(BusinessCenterErrorCode.PREPARER_DOES_NOT_EXIST, errorNameStr);
        }
        return false;
    }

    private static void fillSourceInfos(List<BizProductionBaseImportVo> dataList,
                                        Map<String, BizDomesticOrderBase> domesticOrderBaseMap,
                                        List<String> errorSourcePreparedName,
                                        Map<String, BizExportOrderBase> exportOrderBaseMap) {
        for (BizProductionBaseImportVo importVo : dataList) {
            if (ObjectUtil.equals(importVo.getSourceOrderTypeName(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc())) {
                BizDomesticOrderBase domesticOrderBase = domesticOrderBaseMap.get(importVo.getOrderCode());
                if (ObjectUtil.isNotNull(importVo.getSourcePreparedName())
                        && !importVo.getSourcePreparedName().equals(domesticOrderBase.getPreparedName())) {
                    errorSourcePreparedName.add(importVo.getSourceOrderCode());
                } else {
                    importVo.setSourceOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                    importVo.setSourceOrderId(domesticOrderBase.getOrderId());
                    importVo.setSourcePreparedBy(domesticOrderBase.getPreparedBy());
                }
            } else if (ObjectUtil.isNotNull(importVo.getSourcePreparedName()) &&
                    ObjectUtil.equals(importVo.getSourceOrderTypeName(),
                            BizSourceBillTypeEnum.EXPORT_ORDER.getDesc())) {
                BizExportOrderBase exportOrderBase = exportOrderBaseMap.get(importVo.getOrderCode());
                if (!importVo.getSourcePreparedName().equals(exportOrderBase.getPreparedName())) {
                    errorSourcePreparedName.add(importVo.getSourceOrderCode());
                } else {
                    importVo.setSourceOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                    importVo.setSourceOrderId(exportOrderBase.getId());
                    importVo.setSourcePreparedBy(exportOrderBase.getPreparedBy());
                }
            }
        }
    }

    private static boolean existentValid(int orderBaseCount, List<String> orderCodes, Stream<String> orderBases,
                                         StringBuilder msg) {
        if (orderBaseCount != orderCodes.size()) {
            List<String> existentExportOrderCodes = orderBases.toList();
            Collection<String> nonexistentExportOrders = CollUtil.subtract(orderCodes, existentExportOrderCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentExportOrders);
            msg.append("以下源单编码不存在：").append(errorNameStr);
            throw new ServiceException(BusinessCenterErrorCode.SOURCE_DOCUMENT_CODE_DOES_NOT_EXIST, errorNameStr);
        }
        return false;
    }

    private static void setData(BizProductionOrderPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
    }

    public BaseResult<List<SysUserListVo>> getPrepared(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.prepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUserListVo>> cooperation(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.cooperation(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUserListVo>> creator(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> creator = baseMapper.creator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creator);
    }

    public BaseResult<List<SysUserListVo>> getSalePrepared(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.getSalePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<FileFunnelVo>> saleType(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<FileFunnelVo> result = baseMapper.saleType(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (FileFunnelVo fileFunnelVo : result) {
            if (Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), fileFunnelVo.getValue().intValue())) {
                fileFunnelVo.setLabel(BizSourceBillTypeEnum.EXPORT_ORDER.getDesc());
            } else if (Objects.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), fileFunnelVo.getValue().intValue())) {
                fileFunnelVo.setLabel(BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc());
            } else if (Objects.equals(NumberConstants.LONG_ZERO, fileFunnelVo.getValue())) {
                fileFunnelVo.setLabel(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<SysDept>> getDept(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<Long> deptIds = baseMapper.getDeptId(reqVo);
        if (CollUtil.isEmpty(deptIds)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        List<SysDept> depts = sysDeptService.listByIds(deptIds);
        if (deptIds.contains(NullDefaultConstants.NULL_LONG)) {
            SysDept dept = new SysDept();
            dept.setDeptId(NullDefaultConstants.NULL_LONG);
            Locale locale = UserLocaleContextHolder.getLocale();
            dept.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            depts.add(0, dept);
        }
        return BaseResult.ofSuccess(depts);
    }

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<BizProductionOrderBasePageVo>> getBizProductionOrderList(BizProductionOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<BizProductionOrderBase> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BizProductionOrderBasePageVo> result = baseMapper.getBizProductionOrderList(reqVo, page);
        bizLabelService.setLabelByObjIds(result.getRecords(),
                BizProductionOrderBasePageVo::getId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        Locale locale = UserLocaleContextHolder.getLocale();
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
        result.getRecords().forEach(i -> {
            if (Objects.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setCreateName(createName);
            }
        });
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据生产任务单id分页获取相关产品信息列表
     *
     * @param id     生产任务单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    public BaseResult<Page<BizProductionOrderProduct>> findProductByOrderId(Long id, PageVO pageVO) {
        BizProductionOrderBase orderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Page<BizProductionOrderProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<BizProductionOrderProduct> products = bizProductionOrderProductService.findProductByOrderId(id, page);
        return BaseResult.ofSuccess(products);
    }

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<BizProductionOrderDetailRespVo> getBizProductionOrderBaseById(Long id) {
        BizProductionOrderDetailRespVo result = new BizProductionOrderDetailRespVo();
        // 组织参与查询条件，其它组织的单据查不到即按无数据处理
        BizProductionOrderBaseDetailRespVo orderBase = baseMapper.getBizProductionOrderBaseById(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.equals(orderBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            orderBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        result.setBaseDetail(orderBase);
        result.setProducts(bizProductionOrderProductService.getBizProductionOrderProductByOrderId(id));
        result.setMaterials(bizProductionMaterialService.getBizProductionMaterialStockPriceByOrderId(id));
        result.setCosts(bizCostService.getCostListByBillId(id));
        result.setAttachments(fileRelatedSearchService.getFullFileByObjId(id));
        bizLabelService.setLabelByObjId(result,
                id, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增生产任务单
     *
     * @param productionOrderBaseVo 新增的参数
     * @return 是否新增成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(BizProductionOrderUpdateVo productionOrderBaseVo) {
        ErrorCodeModel errorMessage = checkProductionOrderBase(productionOrderBaseVo);
        if (Objects.nonNull(errorMessage)) {
            return BaseResult.ofFail(errorMessage);
        }

        BizProductionOrderBaseUpdateVo base = productionOrderBaseVo.getBase();
        base.setId(IdWorker.getId());
        BizProductionOrderBase insertBase = getBaseInfo(base);
        base.setOrderCode(insertBase.getOrderCode());
        save(insertBase);
        bizLabelService.addTag(new BizLabelAddVo().withObjId(base.getId())
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(productionOrderBaseVo.getLabels()));
        //  新增产品信息
        bizProductionOrderProductService.insertBatch(insertBase, productionOrderBaseVo.getProductList());

        // 新增物料信息
        bizProductionMaterialService.insertBatch(insertBase.getId(), productionOrderBaseVo.getMaterialList());

        // 费用信息
        handleCost(insertBase.getId(), productionOrderBaseVo.getCost());

        //附件信息
        sysFileService.updateFileRelated(productionOrderBaseVo.getFileReq(), insertBase.getId());

        // 增加溯源记录
        orderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, insertBase.getId(),
                insertBase.getOrderCode(), insertBase.getSourceOrderId());
        return BaseResult.ofSuccess();
    }

    public BizProductionOrderBase getProductionOrderById(Long id) {
        BizProductionOrderBase productionOrderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(productionOrderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
        }
        return productionOrderBase;
    }


    /**
     * 修改数据
     *
     * @param orderUpdateVo 实例对象
     * @param instanceId    流程id
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#orderUpdateVo.base.id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizProductionOrderBase.class, ids = "#orderUpdateVo.base.id")
    public BaseResult<Integer> update(BizProductionOrderUpdateVo orderUpdateVo, Long instanceId) {
        RecordTimeUtil.start("update BizProductionOrderBase");
        BizProductionOrderBaseUpdateVo base = orderUpdateVo.getBase();
        BizProductionOrderBase productionOrderBase = baseMapper.selectById(base.getId());
        Integer flowStatus = productionOrderBase.getFlowStatus();
        if (ObjectUtil.isNull(productionOrderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        ErrorCodeModel errorMessage = checkProductionOrderBase(orderUpdateVo);
        if (Objects.nonNull(errorMessage)) {
            return BaseResult.ofFail(errorMessage);
        }
        commonEditCheckUtils.editCheck(productionOrderBase.getId(), productionOrderBase.getOrderStatus(),
                productionOrderBase.getInstanceId(), flowStatus);

        if (Boolean.FALSE.equals(orderUpdateVo.getIsTemp())) {
            validService.validWithAnno(orderUpdateVo);
            //提交时必须要产品信息
            if (CollUtil.isEmpty(orderUpdateVo.getProductList())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MUST_INCLUDE_PRODUCT);
            }
        }
        BeanUtil.copyProperties(base, productionOrderBase);
        productionOrderBase.setIsTemp(orderUpdateVo.getIsTemp());

        if (ObjectUtil.isNotNull(instanceId)) {
            productionOrderBase.setInstanceId(instanceId);
        }

        if (ObjectUtil.equals(flowStatus, PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(productionOrderBase.getId());
            productionOrderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(productionOrderBase.getCooperationBy())) {
            productionOrderBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        baseMapper.updateById(productionOrderBase);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("update addTag");
        bizLabelService.addTag(new BizLabelAddVo().withObjId(base.getId())
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(orderUpdateVo.getLabels()));
        RecordTimeUtil.stop();
        RecordTimeUtil.start("update updateProducts");
        bizProductionOrderProductService.updateProducts(productionOrderBase, orderUpdateVo.getProductList());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("update updateBatch");
        // 新增物料信息
        bizProductionMaterialService.updateBatch(productionOrderBase.getId(), orderUpdateVo.getMaterialList());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("update handleCost");
        // 费用信息
        handleCost(productionOrderBase.getId(), orderUpdateVo.getCost());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("update uploadFiles");
        //处理附件信息
        uploadFiles(orderUpdateVo);
        RecordTimeUtil.stop();
        // 增加溯源记录
        if (productionOrderBase.getSource().equals(0)) {
            RecordTimeUtil.start("update handleTrace");
            orderTraceService.delete(productionOrderBase.getId());
            orderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, productionOrderBase.getId(),
                    productionOrderBase.getOrderCode(), base.getSourceOrderId());
            RecordTimeUtil.stop();
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizProductionOrderBase.class, ids = "#ids")
    public BaseResult<Boolean> delete(List<Long> ids) {
        //校验审核状态为未提交才可以删除
        List<BizProductionOrderBase> orderBases =
                baseMapper.selectList(new LambdaQueryWrapper<BizProductionOrderBase>()
                        .in(BizProductionOrderBase::getId, ids));
        if (ObjectUtil.notEqual(ids.size(), orderBases.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }

        if (orderBases.stream().anyMatch(order -> downstreamOrderGuardService.hasDownstream(order.getId()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_HAS_DOWNSTREAM_CANNOT_DELETE);
        }

        // 存在自动流转的,不允许被删除
        if (orderBases.stream().anyMatch(order -> order.getSource().equals(1))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_AUTOMATIC_CIRCU_NOT_REMOVE);
        }

        List<Integer> processStatus = orderBases.stream()
                .filter(item -> item.getFlowStatus().equals(PcsFlowStateEnum.PENDING.getCode())
                        || item.getFlowStatus().equals(PcsFlowStateEnum.AGREED.getCode())
                        || item.getFlowStatus().equals(PcsFlowStateEnum.EMPTY.getCode()))
                .map(BizProductionOrderBase::getFlowStatus).toList();
        if (processStatus.contains(PcsFlowStateEnum.PENDING.getCode())
                || processStatus.contains(PcsFlowStateEnum.EMPTY.getCode())
                || processStatus.contains(PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_STATUS_ERROR);
        }

        //删除基本信息数据
        baseMapper.deleteByIds(ids);

        //删除产品列表
        bizProductionOrderProductService.deleteByOrderIds(ids);

        // 删除物料信息
        bizProductionMaterialService.deleteByOrderIds(ids);

        // 删除费用信息
        bizCostService.deleteByBillIds(ids);

        // 删除附件
        sysFileService.deleteFileByObjIds(ids);
        // 下游单据的父级id进行调整
        orderTraceService.updateChildTraceParentId(ids);
        // 删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 发起审核
     *
     * @param approvalReqVo 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#approvalReqVo.orderInfo.base.id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizProductionOrderBase.class, ids = "#approvalReqVo.orderInfo.base.id")
    public BaseResult<Integer> approve(BizProductionOrderApprovalReqVo approvalReqVo) {
        BizProductionOrderUpdateVo orderInfo = approvalReqVo.getOrderInfo();
        if (ObjectUtil.isNull(orderInfo) || ObjectUtil.isNull(orderInfo.getBase())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MUST_INCLUDE_BASE);
        }
        BizProductionOrderBaseUpdateVo base = orderInfo.getBase();
        base.setSubmitDate(new Date());
        // 没有开启审批不允许发起
        Long instanceId = approvalReqVo.getInstanceId();
        if (Objects.isNull(instanceId) || NumberConstants.LONG_ZERO.equals(instanceId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_APPROVE_DISABLE);
        }
        RecordTimeUtil.task("approve BizProductionOrderBase");
        //更新
        BizProductionOrderUpdateVo orderInfo1 = approvalReqVo.getOrderInfo();
        orderInfo1.setIsTemp(Boolean.FALSE);
        BizProductionOrderBase orderBase;
        BizProductionOrderBaseUpdateVo updateBase = orderInfo1.getBase();
        updateBase.setInstanceId(instanceId);
        if (BizCommonCheckUtils.isNewOrder(updateBase.getId())) {
            insert(orderInfo1);
            orderBase = baseMapper.selectById(base.getId());
        } else {
            orderBase = baseMapper.selectById(base.getId());
            BizCommonCheckUtils.validateExistingRecordForApproval(orderBase.getFlowStatus());
            BaseResult<Integer> update = update(orderInfo1, instanceId);
            if (!update.isSuccess()) {
                return update;
            }
        }
        RecordTimeUtil.start("approve autoFreeze");
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaUpdateWrapper<BizProductionOrderBase> updateWrapper = new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(BizProductionOrderBase::getUpdateBy, user.getUserId())
                .set(BizProductionOrderBase::getUpdateTime, new Date())
                .eq(BizProductionOrderBase::getId, base.getId());
        //更新审核状态
        update(updateWrapper);

        productionMaterialReservationRemoteService.reserveAndAllocateAfterSubmission(base.getId());
        RecordTimeUtil.stop();

        //提交审核
        processOperation.createProcess(getPcsSubmitParam(instanceId, base.getId(), orderBase.getOrderCode(), orderBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizProductionOrderBase::getFlowStatus)
                .start();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess();

    }

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#approvalReqVo.orderInfo.base.id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizProductionOrderBase.class, ids = "#approvalReqVo.orderInfo.base.id")
    public BaseResult<Integer> submit(BizProductionOrderApprovalReqVo approvalReqVo) {

        BizProductionOrderUpdateVo orderInfo = approvalReqVo.getOrderInfo();
        if (ObjectUtil.isNull(orderInfo) || ObjectUtil.isNull(orderInfo.getBase())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MUST_INCLUDE_BASE);
        }

        BizProductionOrderBaseUpdateVo base = orderInfo.getBase();
        base.setSubmitDate(new Date());
        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        erpService.performBusinessLogic(approvalReqVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 入库状态 == 已入库 && 入款状态 == 已付款 单据状态变更为已完成
     * 目前缺少付款装填 单据状态统一为执行中
     *
     * @param productionOrderBase 生产任务单
     */
    public void updateProductionStatus(BizProductionOrderBase productionOrderBase) {
        log.info("触发更新生产任务单的状态：{}", JSON.toJSONString(productionOrderBase));
        if (!Objects.equals(productionOrderBase.getEntryStatus(), WmsEntryStatusEnum.IS_ENTRY.getEntryStatus())) {
            log.info("入库状态 != 已入库 单据状态不变");
            return;
        }
        if (!Objects.equals(productionOrderBase.getPaymentStatus(), BizOrderComplateStatusEnum.COMPLETED.getValue())) {
            log.info("付款状态 != 已付款 单据状态不变");
            return;
        }
        LambdaUpdateWrapper<BizProductionOrderBase> updateWrapper = new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizProductionOrderBase::getUpdateTime, new Date())
                .eq(BizProductionOrderBase::getId, productionOrderBase.getId());
        update(updateWrapper);
    }

    /**
     * 生产任务单审核通过操作
     *
     * @param formId 订单id
     * @return 是否成功
     */
    public PcsBizEventResult approved(Long formId) {
        BizProductionOrderBase productionOrderBase = baseMapper.selectById(formId);
        productionOrderBase.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        updateById(productionOrderBase);
        return PcsBizEventResult.success();
    }

    /**
     * 生产任务单审核驳回操作
     *
     * @param formId 订单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long formId) {
        BizProductionOrderBase productionOrderBase = baseMapper.selectById(formId);
        productionOrderBase.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        updateById(productionOrderBase);
        baseMapper.clearSubmitDate(formId);

        productionMaterialReservationRemoteService.cancelAndRelease(formId);
        return PcsBizEventResult.success();
    }

    /**
     * 取消审核
     *
     * @param id 生产任务单主键id
     * @return true or false
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long id) {
        BizProductionOrderBase orderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        //判断状态
        if (ObjectUtil.notEqual(orderBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        orderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(orderBase);
        baseMapper.clearSubmitDate(id);

        productionMaterialReservationRemoteService.cancelAndRelease(id);
        return processOperation.cancel(id);
    }

    /**
     * 修改销售订单对应的对应的生产任务单收款状态
     *
     * @param id            销售订单id
     * @param receiptStatus 修改的收款状态
     */
    public void updateReceiptStatus(Long id, Integer receiptStatus) {
        List<BizProductionOrderBase> orderBases = baseMapper
                .selectList(new LambdaQueryWrapper<BizProductionOrderBase>()
                        .eq(BizProductionOrderBase::getSaleId, id));
        if (CollUtil.isNotEmpty(orderBases)) {
            for (BizProductionOrderBase orderBase : orderBases) {
                orderBase.setReceiptStatus(receiptStatus);
            }
            updateBatchById(orderBases);
        }
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<BizProductionOrderDetailRespVo> result = getBizProductionOrderBaseById(orderId);
        if (result.isSuccess()) {
            BizProductionOrderDetailRespVo data = result.getData();
            data.setPrintOrgId(SecurityUtil.getUser().getOrgId());
            data.setPrintUserId(data.getCreateBy());
            data.setPrintCustomerId(data.getBaseDetail().getCustomerId());
            data.setOrderFlowStatus(data.getBaseDetail().getApprovalStatus());
            data.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(data.getBaseDetail().getInstanceId()));
            return data;
        }
        return null;
    }

    /**
     * 生产任务单导入
     *
     * @param file     上传文件
     * @param response httpresponse
     * @return 返回执行结果
     */
    public BaseResult<Object> excelImport(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(BizProductionBaseImportVo.class);
        importVo.setDataRowIndex(NumberConstants.THREE);
        List<BizProductionBaseImportVo> baseData = ExcelImportUtil.read(file,
                importVo, productionBaseImportValidUtil, response);
        if (CollUtil.isEmpty(baseData)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.IMPORT_PRODUCTION_TASK_ORDER_BASIC_INFORMATION_ERROR);
        }
        log.info(" 生产任务单 ==》 导入生产任务单 基础信息读取完成，接收数量：{}", baseData.size());

        importVo.setSheetNo(1);
        importVo.setClazz(BizProductionProductImportVo.class);
        importVo.setDataRowIndex(NumberConstants.FOUR);
        List<BizProductionProductImportVo> productsData = ExcelImportUtil.read(file,
                importVo, productionProductImportValidUtil, response);
        if (CollUtil.isEmpty(productsData)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.IMPORT_PRODUCT_INFORMATION_ERROR);
        }
        log.info(" 生产任务单 ==》 导入生产任务单 产品信息读取完成，接收数量：{}", productsData.size());

        BaseResult<Object> result = validBaseDataAvailability(baseData);
        if (!result.isSuccess()) {
            return result;
        }

        BaseResult<Object> productResult = validProductDataAvailability(productsData, baseData);
        if (!productResult.isSuccess()) {
            return productResult;
        }

        buildSaveInfos(baseData, productsData);
        return BaseResult.ofSuccess();
    }

    private void buildSaveInfos(List<BizProductionBaseImportVo> baseData, List<BizProductionProductImportVo> productsData) {
        log.info(" 生产任务单 ==》 导入生产任务单 基础信息开始入库：{}", baseData);
        List<BizProductionOrderBase> orderBases = new ArrayList<>();
        for (BizProductionBaseImportVo baseDatum : baseData) {
            BizProductionOrderBase orderBase = new BizProductionOrderBase();
            orderBase.setId(ObjectUtil.isNull(baseDatum.getOrderId()) ? IdWorker.getId() : baseDatum.getOrderId());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_TASK_SHEET, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET,
                    orderBase.getId(), baseDatum.getOrderCode(), orderBase.getOrgId(), orderBase.getTenantId());
            orderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
            orderBase.setOrderTime(baseDatum.getOrderTime());
            orderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
            orderBase.setSaleType(baseDatum.getSourceOrderType());
            orderBase.setSourceOrderId(baseDatum.getSourceOrderId());
            orderBase.setSourceOrderCode(baseDatum.getSourceOrderCode());
            orderBase.setSourcePreparedBy(baseDatum.getSourcePreparedBy());
            orderBase.setSourcePreparedName(baseDatum.getSourcePreparedName());
            orderBase.setCustomerId(baseDatum.getCustomerId());
            OriginalCustomerIdUtil.setOriginalCustomerId(orderBase, BizProductionOrderBase::getOriginalCustomerId,
                    BizProductionOrderBase::getCustomerId, BizProductionOrderBase::setOriginalCustomerId);
            orderBase.setCustomerCode(baseDatum.getCustomerCode());
            orderBase.setDeptName(baseDatum.getDeptName());
            orderBase.setEstimatedDeliveryDate(baseDatum.getDeliveryDate());
            orderBase.setRemark(baseDatum.getRemark());
            orderBase.setCreateBy(baseDatum.getCreateBy());
            orderBase.setCreateName(baseDatum.getCreateName());
            orderBase.setPreparedBy(baseDatum.getCreateBy());
            orderBase.setPreparedName(baseDatum.getCreateName());
            orderBase.setOrgId(SecurityUtil.getUser().getOrgId());
            orderBase.setTenantId(SecurityUtil.getUser().getTenantId());
            orderBases.add(orderBase);

        }

        log.info(" 生产任务单 ==》 导入生产任务单 产品信息开始入库：{}", baseData);
        List<BizProductionOrderProduct> orderProducts = new ArrayList<>();
        for (BizProductionProductImportVo productsDatum : productsData) {
            BizProductionOrderProduct orderProduct = new BizProductionOrderProduct();
            orderProduct.setOrderId(productsDatum.getOrderId());
            orderProduct.setPdId(productsDatum.getPdId());
            orderProduct.setPdCode(productsDatum.getPdCode());
            orderProduct.setPdCnName(productsDatum.getPdCnName());
            orderProduct.setPdEnName(productsDatum.getPdEnName());
            orderProduct.setPdCnModel(productsDatum.getPdCnModel());
            orderProduct.setPdEnModel(productsDatum.getPdEnModel());
            orderProduct.setSpecsCnName(productsDatum.getSpecsCnName());
            orderProduct.setSpecsEnName(productsDatum.getSpecsEnName());
            orderProduct.setProductionNum(new BigDecimal(productsDatum.getProductionNum()));
            orderProduct.setSaleNum(orderProduct.getProductionNum());
            orderProduct.setReplenishmentQuantity(BigDecimal.ZERO);
            orderProduct.setMeterUnitName(productsDatum.getMeterUnitName());
            orderProduct.setUnitPrice(new BigDecimal(productsDatum.getUnitPrice()));
            orderProduct.setOrderAmount(new BigDecimal(productsDatum.getOrderAmount()));
            orderProduct.setProductionCycle(productsDatum.getProductionCycle());
            orderProduct.setRemark(productsDatum.getRemark());
            orderProduct.setTenantId(SecurityUtil.getUser().getTenantId());
            orderProducts.add(orderProduct);
        }
        saveBatch(orderBases);
        bizProductionOrderProductService.saveBatch(orderProducts);
    }

    /**
     * 产品信息校验
     *
     * @param productsData 产品信息
     * @return 验证结果
     */
    private BaseResult<Object> validProductDataAvailability(List<BizProductionProductImportVo> productsData,
                                                            List<BizProductionBaseImportVo> baseData) {
        StringBuilder msg = new StringBuilder();
        //单据编号校验(必须为系统中存在的 || 本次导入的基础数据中存在的)
        List<String> codes = productsData.stream().map(BizProductionProductImportVo::getOrderCode).distinct().toList();

        List<BizProductionOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getOrderCode, codes)
                .eq(BizProductionOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
        List<String> databaseCodes = orderBases.stream().map(BizProductionOrderBase::getOrderCode).collect(Collectors.toList());
        List<String> importingCodes = baseData.stream().map(BizProductionBaseImportVo::getOrderCode)
                .filter(StrUtil::isNotBlank).collect(Collectors.toList());
        databaseCodes.addAll(importingCodes);

        if (codes.size() != databaseCodes.size()) {
            Collection<String> nonexistentOrderCodes = CollUtil.subtract(codes, databaseCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentOrderCodes);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER, errorNameStr);
        }
        Map<String, Long> databaseOrderMap = orderBases.stream()
                .collect(Collectors.toMap(BizProductionOrderBase::getOrderCode, BizProductionOrderBase::getId));


        //产品信息下校验
        List<String> pdCodes = productsData.stream().map(BizProductionProductImportVo::getPdCode).distinct().toList();
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getBaseMapper().selectList(new LambdaQueryWrapper<PdInfoSpu>()
                .in(PdInfoSpu::getPdCode, pdCodes)
                .eq(PdInfoSpu::getOrgId, SecurityUtil.getUser().getOrgId()));
        List<String> databasePdCodes = pdInfoSpus.stream().map(PdInfoSpu::getPdCode).toList();
        if (pdCodes.size() != databasePdCodes.size()) {
            Collection<String> nonexistentPdCodes = CollUtil.subtract(pdCodes, databasePdCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentPdCodes);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER, errorNameStr);
        }
        Map<String, PdInfoSpu> databasePdMap = pdInfoSpus.stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdCode, p -> p));

        //产品名称/型号/规格校验
        List<String> pdNameError = new ArrayList<>();
        List<String> pdModelError = new ArrayList<>();
        List<String> pdSpecsError = new ArrayList<>();
        for (BizProductionProductImportVo productsDatum : productsData) {
            if (databasePdMap.containsKey(productsDatum.getPdCode())) {
                PdInfoSpu pdInfoSpu = databasePdMap.get(productsDatum.getPdCode());
                if (!productsDatum.getPdCnName().equals(pdInfoSpu.getPdCnName())) {
                    pdNameError.add(pdInfoSpu.getPdCode());
                }
                if (!productsDatum.getPdCnModel().equals(pdInfoSpu.getPdCnModel())) {
                    pdModelError.add(pdInfoSpu.getPdCode());
                }
                if (!productsDatum.getSpecsCnName().equals(pdInfoSpu.getSpecsCnName())) {
                    pdSpecsError.add(pdInfoSpu.getPdCode());
                }
            }
        }
        if (CollUtil.isNotEmpty(pdNameError)) {
            String errorNameStr = CharSequenceUtil.join(",", pdNameError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.CHINESE_NAME_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT, errorNameStr);
        }
        if (CollUtil.isNotEmpty(pdModelError)) {
            String errorNameStr = CharSequenceUtil.join(",", pdModelError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.CHINESE_MODEL_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT, errorNameStr);
        }
        if (CollUtil.isNotEmpty(pdSpecsError)) {
            String errorNameStr = CharSequenceUtil.join(",", pdSpecsError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.CHINESE_SPECIFICATION_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT, errorNameStr);
        }

        for (BizProductionProductImportVo productsDatum : productsData) {
            if (databaseOrderMap.containsKey(productsDatum.getOrderCode())) {
                productsDatum.setOrderId(databaseOrderMap.get(productsDatum.getOrderCode()));
            } else {
                long orderId = IdWorker.getId();
                productsDatum.setOrderId(orderId);
                for (BizProductionBaseImportVo baseDatum : baseData) {
                    if (baseDatum.getOrderCode().equals(productsDatum.getOrderCode())) {
                        baseDatum.setOrderId(orderId);
                    }
                }
            }
            //产品信息完善
            if (databasePdMap.containsKey(productsDatum.getPdCode())) {
                PdInfoSpu pdInfoSpu = databasePdMap.get(productsDatum.getPdCode());
                productsDatum.setPdId(pdInfoSpu.getPdId());
                productsDatum.setPdEnName(pdInfoSpu.getPdEnName());
                productsDatum.setPdEnModel(pdInfoSpu.getPdEnModel());
                productsDatum.setSpecsEnName(pdInfoSpu.getSpecsEnName());
            }
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 校验基础信息是否可用
     *
     * @param dataList 产品导入vo
     */
    private BaseResult<Object> validBaseDataAvailability(List<BizProductionBaseImportVo> dataList) {
        StringBuilder msg = new StringBuilder();
        //单据编号校验
        List<String> codes = dataList.stream().map(BizProductionBaseImportVo::getOrderCode)
                .filter(StrUtil::isNotBlank).toList();
        long count = codes.stream().distinct().count();
        if (codes.size() != count) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PRODUCT_CODE_CONTAINS_DUPLICATE_DATA);
        }
        if (Boolean.TRUE.equals(orderCodeCheck(codes, msg))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.DOCUMENT_NUMBER_ALREADY_EXISTS);
        }

        //源单类型校验
        if (Boolean.TRUE.equals(sourceTypeCheck(dataList, msg))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.UNRECOGNIZED_SOURCE_DOCUMENT_TYPE);
        }

        //内销订单源单单号校验
        List<String> domesticOrderCodes = dataList.stream()
                .filter(item -> ObjectUtil.equals(item.getSourceOrderTypeName(),
                        BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc()))
                .map(BizProductionBaseImportVo::getSourceOrderCode).toList();
        long domesticOrderCodeCount = domesticOrderCodes.stream().distinct().count();
        if (domesticOrderCodes.size() != domesticOrderCodeCount) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SOURCE_DOCUMENT_NUMBER_CANNOT_BE_DUPLICATED);
        }

        List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                        .in(BizDomesticOrderBase::getOrderCode, domesticOrderCodes)
                        .eq(BizDomesticOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
        if (existentValid(domesticOrderBases.size(), domesticOrderCodes, domesticOrderBases.stream().map(BizDomesticOrderBase::getOrderCode), msg)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SOURCE_DOCUMENT_CODE_DOES_NOT_EXIST);
        }

        Map<String, BizDomesticOrderBase> domesticOrderBaseMap =
                domesticOrderBases.stream().collect(Collectors.toMap(BizDomesticOrderBase::getOrderCode, p -> p));


        //出口订单源单单号校验
        List<String> exportOrderCodes = dataList.stream()
                .filter(item -> ObjectUtil.equals(item.getSourceOrderTypeName(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getDesc()))
                .map(BizProductionBaseImportVo::getSourceOrderCode).toList();
        long exportOrderIdCount = exportOrderCodes.stream().distinct().count();
        if (exportOrderCodes.size() != exportOrderIdCount) {
            msg.append("源单单号不能重复,请核实！");
            return BaseResult.ofFail(BusinessCenterErrorCode.SOURCE_DOCUMENT_NUMBER_CANNOT_BE_DUPLICATED);
        }
        List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizExportOrderBase>()
                        .in(BizExportOrderBase::getCode, exportOrderCodes)
                        .eq(BizExportOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));

        if (existentValid(exportOrderBases.size(), exportOrderCodes, exportOrderBases.stream().map(BizExportOrderBase::getCode), msg)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SOURCE_DOCUMENT_CODE_DOES_NOT_EXIST);
        }
        Map<String, BizExportOrderBase> exportOrderBaseMap =
                exportOrderBases.stream().collect(Collectors.toMap(BizExportOrderBase::getCode, p -> p));

        //源制单人校验
        List<String> errorSourcePreparedName = new ArrayList<>();
        fillSourceInfos(dataList, domesticOrderBaseMap, errorSourcePreparedName, exportOrderBaseMap);
        if (CollUtil.isNotEmpty(errorSourcePreparedName)) {
            String errorNameStr = CharSequenceUtil.join(",", errorSourcePreparedName);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.SOURCE_PREPARER_DOES_NOT_MATCH_THE_SOURCE_DOCUMENT, errorNameStr);
        }

        //客户编码
        List<String> customerCodes = dataList.stream()
                .map(BizProductionBaseImportVo::getCustomerCode).filter(StrUtil::isNotBlank).toList();
        Map<String, Long> customerMap = new HashMap<>();
        if (Boolean.TRUE.equals(customerCheck(customerCodes, msg, customerMap))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CUSTOMER_CODE_HAS_ISSUES);
        }

        //生产单位
        List<String> deptCodes = dataList.stream()
                .map(BizProductionBaseImportVo::getDeptCode).filter(StrUtil::isNotBlank).toList();
        Map<String, String> deptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(deptCodes)) {
            if (Boolean.TRUE.equals(fillDeptInfo(deptCodes, deptMap, msg))) {
                return BaseResult.ofFail(BusinessCenterErrorCode.PRODUCTION_UNIT_CODE_HAS_ISSUES);
            }
        }

        //制单人
        List<String> createUserCodes = dataList.stream()
                .map(BizProductionBaseImportVo::getCreateUserCode).filter(StrUtil::isNotBlank).distinct().toList();
        Map<String, SysUser> userMap = new HashMap<>();
        if (userCheck(createUserCodes, msg, userMap)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PREPARER_DOES_NOT_EXIST);
        }


        for (BizProductionBaseImportVo importVo : dataList) {
            importVo.setCustomerId(customerMap.get(importVo.getCustomerCode()));
            importVo.setDeptName(deptMap.get(importVo.getDeptCode()));
            SysUser sysUser = userMap.get(importVo.getCreateUserCode());
            if (ObjectUtil.isNotNull(sysUser)) {
                importVo.setCreateBy(sysUser.getUserId());
                importVo.setCreateUserCode(sysUser.getUserCode());
            }

        }

        return BaseResult.ofSuccess();
    }

    private boolean orderCodeCheck(List<String> codes, StringBuilder msg) {
        List<BizProductionOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getOrderCode, codes)
                .eq(BizProductionOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
        if (CollUtil.isNotEmpty(orderBases)) {
            List<String> list = orderBases.stream().map(BizProductionOrderBase::getOrderCode).toList();
            String errorNameStr = CharSequenceUtil.join(",", list);
            throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_NUMBER_ALREADY_EXISTS, errorNameStr);
        }
        return false;
    }

    private boolean userCheck(List<String> createUserCodes, StringBuilder msg, Map<String, SysUser> userMap) {
        if (CollUtil.isNotEmpty(createUserCodes)) {
            //获取当前操作人所属组织下的所有用户id
            List<Long> orgUserIds = userQueryService.getOrgUserIds(SecurityUtil.getUser().getOrgId());

            //获取当前组织下所有满足制单人名称的用户列表
            List<SysUser> sysUsers = userService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysUser>()
                            .in(SysUser::getUserCode, createUserCodes).in(SysUser::getUserId, orgUserIds));
            if (checkCreateUser(sysUsers, createUserCodes, msg)) {
                return true;
            }
            userMap.putAll(sysUsers.stream().collect(Collectors.toMap(SysUser::getUserCode, p -> p)));
        }
        return false;
    }

    private boolean customerCheck(List<String> customerCodes, StringBuilder msg, Map<String, Long> customerMap) {
        if (CollUtil.isNotEmpty(customerCodes)) {
            List<CrmCustomerBase> crmCustomerBases = customerBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                            .in(CrmCustomerBase::getCustomerCode, customerCodes)
                            .eq(CrmCustomerBase::getOrgId, SecurityUtil.getUser().getOrgId()));
            List<String> existentCustomerCodes = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerCode).toList();
            Collection<String> nonexistentCustomerCodes = CollUtil.subtract(customerCodes, existentCustomerCodes);
            if (CollUtil.isNotEmpty(nonexistentCustomerCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentCustomerCodes);
                msg.append("以下客户编码存在问题：").append(errorNameStr);
                throw new ServiceException(BusinessCenterErrorCode.CUSTOMER_CODE_HAS_ISSUES, errorNameStr);
            }
            customerMap.putAll(crmCustomerBases
                    .stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerCode, CrmCustomerBase::getCustomerId)));
        }
        return false;
    }

    public Boolean fillDeptInfo(List<String> deptCodes, Map<String, String> deptMap, StringBuilder msg) {
        List<SysDept> sysDeptList = deptService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<SysDept>()
                        .in(SysDept::getDeptCode, deptCodes)
                        .eq(SysDept::getOrgId, SecurityUtil.getUser().getOrgId()));
        List<String> existentDeptCodes = sysDeptList.stream().map(SysDept::getDeptCode).toList();
        Collection<String> nonexistentDeptCodes = CollUtil.subtract(deptCodes, existentDeptCodes);
        if (CollUtil.isNotEmpty(nonexistentDeptCodes)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentDeptCodes);
            throw new ServiceException(BusinessCenterErrorCode.PRODUCTION_UNIT_CODE_HAS_ISSUES, errorNameStr);
        }
        deptMap.putAll(sysDeptList.stream().collect(Collectors.toMap(SysDept::getDeptCode, SysDept::getDeptName)));
        return false;
    }

    public List<WmsOutboundSaleSupplyInfoVo> findProductionPdInfosBySaleIds(List<Long> saleIds, List<Long> pdIds) {
        return baseMapper.findProductionPdInfosBySaleIds(saleIds, pdIds);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<BizProductionOrderBase> manages = this.list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getId, ids));
        for (BizProductionOrderBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getOrderCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }

    public List<BizProductionInfosForSaleProfitDTO> selectProductionInfoBySaleId(List<Long> saleIds) {
        return baseMapper.selectOrderAmountBySaleId(saleIds);
    }

    public List<BizProductionOrderBase> getProductionOrderBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizProductionOrderBase::getSourceOrderId, sourceOrderId);
        wrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 通过多个上游单据id批量查询下游生产任务单
     *
     * @param sourceOrderIds 上游单据id集合
     * @return 生产任务单集合
     */
    public List<BizProductionOrderBase> getProductionOrderBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizProductionOrderBase::getSourceOrderId, sourceOrderIds);
        wrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }


    /**
     * 根据源订单id获取生产任务单
     *
     * @param sourceOrderId 来源订单id
     * @return 生产任务单集合
     */
    public List<BizProductionOrderBase> getProductionBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizProductionOrderBase::getSourceOrderId, sourceOrderId);
        return super.list(wrapper);
    }

    /**
     * 获取提交参数
     *
     * @param instanceId 流程实例id
     * @param orderId    订单id
     * @param orderCode  订单编号
     * @param orderBase  订单对象
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long orderId, String orderCode, BizProductionOrderBase orderBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(orderId);
        p.setFormCode(orderCode);
        p.setPreparedBy(orderBase.getPreparedBy());
        p.setPreparedName(orderBase.getPreparedName());
        // 生产部门同步到审核中心所属部门（产品确认两字段同值）
        p.setDeptId(orderBase.getDeptId());
        p.setDeptName(orderBase.getDeptName());
        p.setBillDate(orderBase.getOrderTime());
        p.setBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        p.setBizFormData(orderBase);
        return p;
    }


    /**
     * 根据供货计划单查询对应生产任务单和入库单信息
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return #{@link List<BizProductionEntryTraceVo>}
     */
    public List<BizProductionEntryTraceVo> getProductionEntriesBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return List.of();
        }
        List<BizProductionEntryTraceVo> productionEntryBySourceOrderId = baseMapper.getProductionEntriesBySourceOrderIds(sourceOrderIds);
        bizLabelService.setLabelByObjIds(productionEntryBySourceOrderId,
                BizProductionEntryTraceVo::getId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return productionEntryBySourceOrderId;
    }

    /**
     * 批量修改生产任务单协作人
     *
     * @param reqVo 批量修改生产任务单协作人
     */
    public BaseResult<Boolean> batchEditCoop(BizProductionOrderBatchEditReqVo reqVo) {
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<BizProductionOrderBase> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
            }
            wrapper.in(BizProductionOrderBase::getId, orderIds);
        } else {
            BizProductionOrderPageReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<BizProductionOrderBasePageVo> pageBaseResult = getBizProductionOrderList(pageReqVo).getData();
            List<BizProductionOrderBasePageVo> records = pageBaseResult.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
            }
            wrapper.in(BizProductionOrderBase::getId,
                    records.stream().map(BizProductionOrderBasePageVo::getId).toList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.eq(BizProductionOrderBase::getOrgId, user.getOrgId());
        wrapper.set(BizProductionOrderBase::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(BizProductionOrderBase::getUpdateTime, new Date());
        wrapper.set(BizProductionOrderBase::getUpdateBy, user.getUserId());
        return BaseResult.ofSuccess(update(wrapper));
    }

    /**
     * 根据BOM ID获取生产任务单数量
     *
     * @param bomIdList bomIdList
     * @return 数量
     */
    public Integer countByBomId(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return 0;
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        return baseMapper.countByBomId(user.getOrgId(), bomIdList);
    }

    /**
     * 费用信息处理
     *
     * @param id   生产任务单主键id
     * @param cost 费用信息封装
     */
    private void handleCost(Long id, BizCostManageVo cost) {
        if (Objects.isNull(cost)) {
            return;
        }
        cost.setBillId(id);
        bizCostService.costManage(cost);
    }

    private void uploadFiles(BizProductionOrderUpdateVo orderAddVo) {
        sysFileService.updateFileRelated(orderAddVo.getFileReq(), orderAddVo.getBase().getId());
    }

    /**
     * 获取base信息
     *
     * @param base 传入的base信息
     * @return base信息
     */
    private BizProductionOrderBase getBaseInfo(BizProductionOrderBaseUpdateVo base) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizProductionOrderBase insertBase = new BizProductionOrderBase();
        BeanUtils.copyProperties(base, insertBase);
        // 获取编码信息
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_TASK_SHEET, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, insertBase.getId(),
                base.getOrderCode(), user.getOrgId(), user.getTenantId());
        insertBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        insertBase.setSource(0);
        insertBase.setOrgId(user.getOrgId());
        insertBase.setOrgName(user.getOrgName());
        insertBase.setIsTemp(Boolean.FALSE);
        insertBase.setCreateName(user.getRealName());
        insertBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        return insertBase;
    }


    /**
     * 查看产品仓库仓位信息
     *
     * <p>按生产任务单物料行查询 WMS 行级分配事实，返参为"外层产品信息 + SKU 页签"
     * 结构（2026-08-27 对齐拣配包装 allocation/detail）。物料行为 SKU 级，页签仅含
     * 当前物料行一个 SKU。生成领料单编辑态单据尚未创建，发货数量不赋值；订单数量
     * 为任务行领料需求量，拣配数量（已拣待发合计）在页签展示。</p>
     *
     * @param id         生产任务单id
     * @param materialId 物料单id
     * @return 仓库仓位信息
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(Long id, Long materialId) {
        BizProductionOrderBase productionOrderBase = getById(id);
        if (Objects.isNull(productionOrderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
        }
        // 1. 查询产品信息并定位当前物料行
        List<BizProductionMaterialRespVo> materialList = bizProductionMaterialService.getBizProductionMaterialByOrderId(id);
        materialList = materialList.stream().filter(materialTmp -> materialTmp.getMaterialId().equals(materialId)).toList();
        if (CollUtil.isEmpty(materialList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_NOT_EXIST);
        }

        // 2. 按任务物料行查询 WMS 行级分配事实
        List<Long> materialIds = materialList.stream().map(BizProductionMaterialRespVo::getMaterialId).toList();
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine =
                requisitionAllocationQueryService.queryByMaterialLines(productionOrderBase, materialIds);

        // 3. 获取产品档案sku信息
        List<Long> skuPdIds = materialList.stream().map(BizProductionMaterialRespVo::getSkuPdId).distinct().toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        Map<Long, String> supplierNameMap = skuPageVos.stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, PdSkuPageVo::getSupplierName));

        // 4. 组装"外层产品信息 + SKU 页签"结构（物料行为 SKU 级，仅含当前行一个页签）
        BizProductionMaterialRespVo productSkuInfo = materialList.get(0);
        List<AllocatedInventoryRespDto> allocations = allocationsByLine.get(productSkuInfo.getMaterialId());
        if (CollUtil.isEmpty(allocations)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
        }
        WmsAllocatedInventorySkuTabRespVo skuTab = requisitionAllocationQueryService.buildSkuTab(
                productSkuInfo.getSkuPdId(), productSkuInfo.getSkuPdCode(), allocations,
                WmsAllocatedPositionUtil.toBaseDate(productionOrderBase.getSubmitDate()),
                productionOrderBase.getSubmitDate() != null);
        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        result.setPdId(productSkuInfo.getPdId());
        result.setPdCode(productSkuInfo.getPdCode());
        result.setPdCnName(productSkuInfo.getPdCnName());
        result.setMeterUnitName(productSkuInfo.getMeterUnitName());
        result.setOrderNum(productSkuInfo.getMaterialQuantity());
        result.setSupplierName(supplierNameMap.get(productSkuInfo.getSkuPdId()));
        result.setAllocatedQty(skuTab.getAllocatedQty());
        result.setSkuTabs(List.of(skuTab));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 创建生产任务单校验
     *
     * @param productionOrderBaseVo 创建生产任务单
     * @return 错误信息
     */
    private ErrorCodeModel checkProductionOrderBase(BizProductionOrderUpdateVo productionOrderBaseVo) {
        List<BizProductionOrderProductUpdateVo> orderProductList = productionOrderBaseVo.getProductList();
        if (CollUtil.isNotEmpty(orderProductList)) {
            Map<Long, List<BizProductionOrderProductUpdateVo>> productSkuPdIdMap = orderProductList.stream().collect(Collectors.groupingBy(BizProductionOrderProductUpdateVo::getSkuPdId));
            if (productSkuPdIdMap.entrySet().stream().anyMatch(entry -> entry.getValue().size() > 1)) {
                return PmErrorCode.PM_OUTSOURCING_PRODUCT_ERROR;
            }
        }

        List<BizProductionMaterialUpdateVo> orderMaterialList = productionOrderBaseVo.getMaterialList();
        if (CollUtil.isNotEmpty(orderMaterialList)) {
            Map<String, List<BizProductionMaterialUpdateVo>> skuIdBomIdMap = orderMaterialList.stream().collect(Collectors.groupingBy(BizProductionMaterialUpdateVo::getSkuBomKey));
            if (skuIdBomIdMap.entrySet().stream().anyMatch(entry -> entry.getValue().size() > 1)) {
                return PmErrorCode.PM_OUTSOURCING_MATERIAL_ERROR;
            }
        }
        return null;
    }

    /**
     * 选择生产任务单
     *
     * @param page  分页参数
     * @param reqVO 查询参数
     * @return 分页结果
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page, FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBill(page, reqVO);
    }

}
