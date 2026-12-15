package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizSaleInquiryReceiveRelateMapper;
import com.huake.erp.business.dao.BizSaleInquirySheetMapper;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizChatMember;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquiryReceiveRelate;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.BizTodoInquiryPurPrepared;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.purchase.BizPurInquiryProductService;
import com.huake.erp.business.service.purchase.BizPurInquirySheetService;
import com.huake.erp.business.service.purchase.BizPurInquirySkuLadderPriceService;
import com.huake.erp.business.vo.req.BizSaleInquiryCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizSaleInquirySheetReqVo;
import com.huake.erp.business.vo.req.BizSaleInquirySheetVO;
import com.huake.erp.business.vo.req.sale.BizSaleInquiryAgainReqVO;
import com.huake.erp.business.vo.resp.BizGenerateSaleQuotationVo;
import com.huake.erp.business.vo.resp.BizInquiryResultRespVO;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetAuthorityRespVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetReceiveRespVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictDataService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 销售询价单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.CHAT_MESSAGE_FILE})
public class BizSaleInquirySheetService extends ServiceImpl<BizSaleInquirySheetMapper, BizSaleInquirySheet> implements IFileObjService {

    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private CrmChargeUserService chargeUserService;
    @Resource
    private BizSaleInquirySheetService selfService;
    @Resource
    private BizChatGroupService chatGroupService;
    @Resource
    private BizSaleInquirySheetMapper saleInquirySheetMapper;
    @Resource
    private BizSaleInquiryReceiveRelateMapper receiveRelateMapper;
    @Resource
    private BizSaleInquiryProductService inquiryProductService;
    @Resource
    private SysDictDataService dictDataService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private BizPurInquirySheetService purInquirySheetService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizInquiryResultService bizInquiryResultService;
    @Resource
    private BizPurInquiryProductService purInquiryProductService;
    @Resource
    private BizPurInquirySkuLadderPriceService purInquirySkuLadderPriceService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private BizChatMemberService chatMemberService;
    @Resource
    private BizTodoInquiryPurPreparedService bizTodoInquiryPurPreparedService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    private static final String CUSTOMER_NAME = "****公司";

    /**
     * 新增销售询价单
     *
     * @param inquirySheetVo 销售询价单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALES_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> save(BizSaleInquirySheetVO inquirySheetVo) {
        // 校验
        securityVerification(inquirySheetVo);

        // 产品唯一性校验
        productUniqueVerify(inquirySheetVo);

        SecurityUserInfo userInfo = SecurityUtil.getUser().getOriginalUser();

        // 按「中文名+英文名」复合键解析计量单位，兜底回填英文名与符号（表无对应列，仅随对象流转供后续链路使用）
        sysMeteringUnitService.enrichMeterUnit(inquirySheetVo.getAddAndEditProductList(),
                BizSaleInquiryProduct::getMeterUnitName, BizSaleInquiryProduct::getMeterUnitEnName,
                BizSaleInquiryProduct::setMeterUnitEnName, BizSaleInquiryProduct::setMeterUnitSymbol);

        // 保存询价单数据
        BizSaleInquirySheet saleInquirySheet = saveSaleInquiryBaseInfo(inquirySheetVo, userInfo);
        Long saleInquiryId = saleInquirySheet.getInquiryId();

        List<BizFileReq> fileReqs = new ArrayList<>();
        // 保存询价单产品信息
        inquiryProductService.insertInquiryProductBatch(saleInquiryId, inquirySheetVo.getAddAndEditProductList(), fileReqs);

        // 保存询价单接收人关联信息
        List<Long> addReceivedList = inquirySheetVo.getAddReceivedList();
        HashSet<Long> addReceivedSet = new HashSet<>(addReceivedList);
        insertReceiveRelateBatch(saleInquiryId, addReceivedSet);
        // 初始化聊天群组、群组成员信息
        Set<Long> groupMembers = getGroupMembers(addReceivedSet, saleInquirySheet);
        initChatGroup(saleInquirySheet, groupMembers);

        // 插入附件信息中的orderId
        fileDataHandle(saleInquiryId, inquirySheetVo, fileReqs);

        return BaseResult.ofSuccess(saleInquirySheet.getInquiryId());
    }

    private static void productUniqueVerify(BizSaleInquirySheetVO inquirySheetVo) {
        /*
          校验产品唯一性：产品名称、产品型号、产品规格
          1. 如果三个字段都为空，则不进行校验
          2. 如果不为空，则根据上述三个字段进行唯一性校验
         */
        if (CollUtil.isNotEmpty(inquirySheetVo.getAddAndEditProductList())) {
            List<BizSaleInquiryProduct> newInquiryProducts = inquirySheetVo.getAddAndEditProductList();
            // 过滤掉三个字段都为空的产品进行校验产品唯一性
            List<VerifySameProduct> verifySameProducts = newInquiryProducts.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getPdCnName())
                            || CharSequenceUtil.isNotBlank(i.getPdCnModel())
                            || CharSequenceUtil.isNotBlank(i.getSpecsCnName()))
                    .map(i -> new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel())).toList();

            Set<VerifySameProduct> verifySameProductSet = new HashSet<>(verifySameProducts);
            if (verifySameProducts.size() != verifySameProductSet.size()) {
                throw new ServiceException(BusinessCenterErrorCode.E39434);
            }
        }
    }

    @NotNull
    private static Set<Long> getGroupMembers(Set<Long> addReceivedSet, BizSaleInquirySheet saleInquirySheet) {
        // 添加询价人、协作人进入聊天群组
        if (Objects.nonNull(saleInquirySheet.getCooperationBy())
                && !NumberConstants.LONG_ZERO.equals(saleInquirySheet.getCooperationBy())) {
            addReceivedSet.add(saleInquirySheet.getCooperationBy());
        }
        if (Objects.nonNull(saleInquirySheet.getPreparedBy())
                && !NumberConstants.LONG_ZERO.equals(saleInquirySheet.getPreparedBy())) {
            addReceivedSet.add(saleInquirySheet.getPreparedBy());
        }
        return addReceivedSet;
    }

    @NotNull
    private BizSaleInquirySheet saveSaleInquiryBaseInfo(BizSaleInquirySheetVO inquirySheetVo, SecurityUserInfo userInfo) {
        BizSaleInquirySheet saleInquirySheet = new BizSaleInquirySheet();
        BeanUtils.copyProperties(inquirySheetVo, saleInquirySheet);
        saleInquirySheet.setOrgId(userInfo.getOrgId());
        saleInquirySheet.setCreateBy(userInfo.getUserId());
        saleInquirySheet.setCreateName(userInfo.getRealName());
        saleInquirySheet.setInquiryId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SALES_INQUIRY_SHEET,
                BizSourceBillTypeEnum.SALES_INQUIRY_SHEET,
                saleInquirySheet.getInquiryId(),
                saleInquirySheet.getSheetCode(),
                userInfo.getOrgId(),
                userInfo.getTenantId());
        saleInquirySheet.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 保存入库
        baseMapper.insert(saleInquirySheet);
        return saleInquirySheet;
    }

    private void securityVerification(BizSaleInquirySheetVO inquirySheetVo) {
        // 校验客户信息
        CrmCustomerBase customerBase = customerBaseService.getById(inquirySheetVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        // 判断接收人不能为当前询价人
        if (CollUtil.isNotEmpty(inquirySheetVo.getAddReceivedList())
                && inquirySheetVo.getAddReceivedList().contains(inquirySheetVo.getPreparedBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INQUIRER_CANNOT_NOT_RECIPIENT);
        }
    }


    /**
     * 初始化销售询价单聊天群组信息
     *
     * @param saleInquirySheet 询价单信息
     */
    private void initChatGroup(BizSaleInquirySheet saleInquirySheet, Set<Long> groupMembers) {
        BizChatGroup chatGroup = new BizChatGroup();
        chatGroup.setBillId(saleInquirySheet.getInquiryId());
        chatGroup.setBillType(BizSourceBillTypeEnum.SALES_INQUIRY_SHEET.getValue());
        chatGroup.setCustomerId(saleInquirySheet.getCustomerId());
        BaseResult<BizChatGroup> chatGroupBaseResult = chatGroupService.init(chatGroup, groupMembers);
        if (chatGroupBaseResult.isSuccess()) {
            BizChatGroup bizChatGroup = chatGroupBaseResult.getData();
            saleInquirySheet.setChatGroupId(bizChatGroup.getGroupId());
        }
    }


    /**
     * 删除销售询价单
     *
     * @param ids 销售询价单id集合
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleInquirySheet.class, ids = "#ids")
    public BaseResult<String> delete(List<Long> ids) {
        // 逻辑删除
        baseMapper.deleteByIds(ids);

        // 查询所有询价产品主键ID
        List<BizSaleInquiryProduct> inquiryProducts = inquiryProductService.listByInquiryIds(ids);
        List<Long> tempFileObjIds = inquiryProducts.stream()
                .filter(i -> Boolean.FALSE.equals(i.getIsGeneratePurInquiry()))
                .map(BizSaleInquiryProduct::getTempFileObjId).filter(Objects::nonNull).collect(Collectors.toList());
        // 删除产品对应的产品图片
        // 删除询价单的附件和聊天附件
        if (CollUtil.isNotEmpty(tempFileObjIds)) {
            tempFileObjIds.addAll(ids);
            sysFileService.deleteFileByObjIds(tempFileObjIds);
        } else {
            sysFileService.deleteFileByObjIds(ids);
        }

        // 删除对应的询价产品
        inquiryProductService.deleteBySheetIds(ids);

        return BaseResult.ofSuccess();
    }

    @OperationPermissionCheck(objClass = BizSaleInquirySheet.class, ids = "#ids")
    public BaseResult<String> checkDelete(List<Long> ids) {
        // 校验参数
        if (ObjectUtil.isEmpty(ids)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        LambdaQueryWrapper<BizSaleInquirySheet> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BizSaleInquirySheet::getInquiryId, ids)
                .ne(BizSaleInquirySheet::getSheetStatus, BizInquiryStatusEnum.CONSULTING.getValue());
        List<BizSaleInquirySheet> saleInquirySheets = baseMapper.selectList(queryWrapper);
        if (CollUtil.isNotEmpty(saleInquirySheets)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.STATUS_DOES_NOT_MEET_THE_DELETION_RULES);
        }

        // 查询所有对应的询价产品信息
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = inquiryProductService.listByInquiryIds(ids);
        List<Long> purInquiryIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getPurInquiryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(purInquiryIds)) {
            return BaseResult.ofSuccess();
        }

        List<BizPurInquirySheet> bizPurInquirySheets = purInquirySheetService.listByIds(purInquiryIds);
        if (CollUtil.isNotEmpty(bizPurInquirySheets)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.STATUS_DOES_NOT_MEET_THE_DELETION_RULES);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 修改销售询价单
     *
     * @param id             销售询价单id
     * @param inquirySheetVo 修改参数实体类
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleInquirySheet.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALES_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.UPDATE, ids = "#id")
    public BaseResult<Long> edit(Long id, BizSaleInquirySheetVO inquirySheetVo) {
        // 校验
        BizSaleInquirySheet saleInquirySheet = getBizSaleInquirySheetById(id);

        // 产品唯一性校验
        productUniqueVerify(inquirySheetVo);

        // 按「中文名+英文名」复合键解析计量单位，兜底回填英文名与符号（表无对应列，仅随对象流转供后续链路使用）
        sysMeteringUnitService.enrichMeterUnit(inquirySheetVo.getAddAndEditProductList(),
                BizSaleInquiryProduct::getMeterUnitName, BizSaleInquiryProduct::getMeterUnitEnName,
                BizSaleInquiryProduct::setMeterUnitEnName, BizSaleInquiryProduct::setMeterUnitSymbol);


        // 接收人和群组成员处理
        receiveAndGroupMembersHandle(id, inquirySheetVo, saleInquirySheet);

        // 更新销售询价单基础信息
        BeanUtil.copyProperties(inquirySheetVo, saleInquirySheet);
        baseMapper.updateById(saleInquirySheet);

        // 单据状态变更为已完成时，采购询价单对应的销售询价单都已完成时，同步采购询价单的状态为已完成
        if (BizInquiryStatusEnum.COMPLETED.getValue().equals(saleInquirySheet.getSheetStatus())) {
            selfService.sheetCompletedBusinessProcess(id);
        }

        // 处理删除的询价产品
        deletedInquiryProductsHandle(inquirySheetVo);

        // 更新询价产品中的产品信息
        List<BizFileReq> fileReqs = new ArrayList<>();
        inquiryProductUpdateOperation(id, inquirySheetVo, fileReqs);

        //修改销售询价单附件信息
        fileDataHandle(id, inquirySheetVo, fileReqs);

        return BaseResult.ofSuccess(id);
    }

    private void deletedInquiryProductsHandle(BizSaleInquirySheetVO inquirySheetVo) {
        if (CollUtil.isNotEmpty(inquirySheetVo.getDeleteProductIds())) {
            List<Long> deleteProductIds = inquirySheetVo.getDeleteProductIds();
            // 更新询价产品信息(删除关联信息)
            inquiryProductService.removeByIds(deleteProductIds);
            // 删除对应产品图片
            sysFileService.deleteFileByObjIds(deleteProductIds);
        }
    }

    private void fileDataHandle(Long id, BizSaleInquirySheetVO inquirySheetVo, List<BizFileReq> fileReqs) {
        if (CollUtil.isNotEmpty(inquirySheetVo.getFileReq())) {
            inquirySheetVo.getFileReq().forEach(i -> i.setObjId(id));
            fileReqs.addAll(inquirySheetVo.getFileReq());
        }
        sysFileService.updateFileRelated(fileReqs);
    }

    private void inquiryProductUpdateOperation(Long id, BizSaleInquirySheetVO inquirySheetVo, List<BizFileReq> fileReqs) {
        if (CollUtil.isNotEmpty(inquirySheetVo.getAddAndEditProductList())) {
            List<BizSaleInquiryProduct> addAndEditProductList = inquirySheetVo.getAddAndEditProductList();

            List<BizPurInquiryProductSpu> update = new ArrayList<>();
            List<BizSaleInquiryProduct> addProducts = new ArrayList<>();
            List<BizSaleInquiryProduct> updateProducts = new ArrayList<>();
            List<BizInquiryResult> updateInquiryResults = new ArrayList<>();

            // 处理新增的产品数据
            // 新增且未建档的产品数据处理
            newUnFiledProductDataHandle(addAndEditProductList, addProducts);

            // 修改且未建档的产品数据处理
            editUnFiledProductDataHandle(id, addAndEditProductList, update, updateProducts, fileReqs);

            // 新增且已建档或修改已建档的产品数据处理
            newOrEditFiledProductDataHandle(id, addAndEditProductList, update, addProducts, inquirySheetVo, updateInquiryResults, updateProducts);

            // 更新采购询价单对应产品数据，保存销售询价单新增的产品数据
            if (CollUtil.isNotEmpty(update)) {
                purInquiryProductService.updateBatchById(update);
            }
            // 新增询价产品信息(新增关联信息)
            inquiryProductService.insertInquiryProductBatch(id, addProducts, fileReqs);
            // 更新询价产品信息(更新关联信息)
            inquiryProductService.updateInquiryProductBatch(updateProducts, fileReqs);
        }
    }

    private void editUnFiledProductDataHandle(Long id,
                                              List<BizSaleInquiryProduct> addAndEditProductList,
                                              List<BizPurInquiryProductSpu> update,
                                              List<BizSaleInquiryProduct> updateProducts,
                                              List<BizFileReq> fileReqs) {
        List<BizSaleInquiryProduct> editUnFiledProducts = addAndEditProductList.stream()
                .filter(i -> Objects.nonNull(i.getId()) && Objects.isNull(i.getPdId())).toList();
        List<Long> saleInquiryProductIds = editUnFiledProducts.stream().map(BizSaleInquiryProduct::getId).toList();
        // 根据销售询价单询价产品主键ID查询对应的采购询价产品
        Map<Long, BizPurInquiryProductSpu> collect = new HashMap<>();
        if (CollUtil.isNotEmpty(saleInquiryProductIds)) {
            List<BizPurInquiryProductSpu> purInquiryProductSpus =
                    purInquiryProductService.queryAllBySaleInquiryPdIdsAndSaleInquiryId(saleInquiryProductIds, id);
            collect = purInquiryProductSpus.stream()
                    .collect(Collectors.toMap(BizPurInquiryProductSpu::getSaleInquiryProductId, Function.identity(),
                            (k1, k2) -> k1));
        }

        for (BizSaleInquiryProduct i : editUnFiledProducts) {
//            if (Objects.nonNull(i.getFileReq())) {
//                BizFileReq fileReq = i.getFileReq();
//                if (Objects.isNull(fileReq.getObjId())) {
//                    long tempFileObjId = IdWorker.getId();
//                    fileReq.setObjId(tempFileObjId);
//                    i.setTempFileObjId(tempFileObjId);
//                }
//                fileReqs.add(i.getFileReq());
//            }
            if (CollUtil.isNotEmpty(collect) && collect.containsKey(i.getId())) {
                BizPurInquiryProductSpu purInquiryProductSpu = collect.get(i.getId());
                purInquiryProductSpu.setPdCnName(i.getPdCnName());
                purInquiryProductSpu.setPdCnModel(i.getPdCnModel());
                purInquiryProductSpu.setSpecsCnName(i.getSpecsCnName());
                purInquiryProductSpu.setPdNumber(i.getPdNumber());
                purInquiryProductSpu.setPdRemark(i.getPdRemark());
                purInquiryProductSpu.setMeterUnitName(i.getMeterUnitName());
                purInquiryProductSpu.setTempFileObjId(i.getTempFileObjId());

                i.setPurInquiryId(purInquiryProductSpu.getInquiryId());
                i.setPurInquiryProductSpuId(purInquiryProductSpu.getId());
                i.setIsGeneratePurInquiry(Boolean.TRUE);

                update.add(purInquiryProductSpu);
            }
            updateProducts.add(i);
        }
    }

    private void newOrEditFiledProductDataHandle(Long id,
                                                 List<BizSaleInquiryProduct> addAndEditProductList,
                                                 List<BizPurInquiryProductSpu> update,
                                                 List<BizSaleInquiryProduct> addProducts,
                                                 BizSaleInquirySheetVO inquirySheetVo,
                                                 List<BizInquiryResult> updateInquiryResults,
                                                 List<BizSaleInquiryProduct> updateProducts) {
        List<BizSaleInquiryProduct> newOrEditFieldProducts = addAndEditProductList.stream()
                .filter(i -> Objects.nonNull(i.getPdId())).toList();
        List<Long> samePdIds = newOrEditFieldProducts.stream().map(BizSaleInquiryProduct::getPdId).toList();
        // 根据产品ID在采购询价单中查询相似的产品
        // 如果有相似产品则进行关联
        List<BizPurInquiryProductSpu> exists = new ArrayList<>();
        if (CollUtil.isNotEmpty(samePdIds)) {
            exists = purInquiryProductService.queryAllBySamePdIdsAndSaleInquiryId(id, samePdIds);
        }

        Map<Long, List<BizInquiryResult>> inquiryResultMap = new HashMap<>();
        Map<Long, BizPurInquiryProductSpu> purInquiryProductSpuMap = new HashMap<>();
        if (CollUtil.isNotEmpty(exists)) {
            purInquiryProductSpuMap = exists.stream()
                    .collect(Collectors.toMap(BizPurInquiryProductSpu::getPdId, Function.identity(), (k1, k2) -> k1));
            // 查询已报价的询价结果
            List<Long> purInquiryProductSpuIds = exists.stream().map(BizPurInquiryProductSpu::getId).toList();
            List<BizInquiryResult> quotedInquiryResults = bizInquiryResultService.queryAllByPurInquiryProductSpuIds(purInquiryProductSpuIds);
            inquiryResultMap = quotedInquiryResults.stream()
                    .collect(Collectors.groupingBy(BizInquiryResult::getPurInquiryProductSpuId));
        }

        for (BizSaleInquiryProduct i : newOrEditFieldProducts) {
            boolean isNew = false;
            if (Objects.isNull(i.getId())) {
                isNew = true;
                long inquiryProductId = IdWorker.getId();
                i.setId(inquiryProductId);
                i.setPurInquiryId(null);
                i.setPurInquiryCode(null);
                i.setPurInquiryProductSpuId(null);
                i.setIsGeneratePurInquiry(Boolean.FALSE);
                i.setTempFileObjId(null);
                i.setIsAllot(Boolean.FALSE);
                i.setIsInquiry(Boolean.FALSE);
            }
            if (purInquiryProductSpuMap.containsKey(i.getPdId())) {
                BizPurInquiryProductSpu bizPurInquiryProductSpu = purInquiryProductSpuMap.get(i.getPdId());
                i.setPurInquiryId(bizPurInquiryProductSpu.getInquiryId());
                i.setPurInquiryProductSpuId(bizPurInquiryProductSpu.getId());
                i.setIsGeneratePurInquiry(Boolean.TRUE);

                bizPurInquiryProductSpu.setSaleInquiryProductId(i.getId());
                bizPurInquiryProductSpu.setPdCnName(i.getPdCnName());
                bizPurInquiryProductSpu.setPdCnModel(i.getPdCnModel());
                bizPurInquiryProductSpu.setSpecsCnName(i.getSpecsCnName());
                bizPurInquiryProductSpu.setMeterUnitName(i.getMeterUnitName());

                if (inquiryResultMap.containsKey(bizPurInquiryProductSpu.getId())) {
                    List<BizInquiryResult> bizInquiryResults = inquiryResultMap.get(bizPurInquiryProductSpu.getId());
                    bizInquiryResults.forEach(e -> {
                        e.setPdCnName(i.getPdCnName());
                        e.setPdCnModel(i.getPdCnModel());
                        e.setSpecsCnName(i.getSpecsCnName());
                        e.setSaleInquiryProductId(i.getId());
                        e.setSalePreparedBy(inquirySheetVo.getPreparedBy());
                    });
                    updateInquiryResults.addAll(bizInquiryResults);
                }
                update.add(bizPurInquiryProductSpu);
            }
            if (isNew) {
                addProducts.add(i);
            } else {
                updateProducts.add(i);
            }
        }
    }

    private void newUnFiledProductDataHandle(List<BizSaleInquiryProduct> addAndEditProductList,
                                             List<BizSaleInquiryProduct> addProducts) {
        // 处理新增的未建档且有产品信息的产品
        List<BizSaleInquiryProduct> newUnFiledProducts = addAndEditProductList.stream()
                .filter(i -> Objects.isNull(i.getId())
                        && Objects.isNull(i.getPdId())).toList();
        addProducts.addAll(newUnFiledProducts);
    }

    private void updatePurInquiryProductSpuData(List<BizInquiryResult> needUpdateInquiryResults) {
        // 拿到已生成采购询价单的所有采购询价产品spu主键ID
        List<Long> purInquiryProductIds = needUpdateInquiryResults.stream().map(BizInquiryResult::getPurInquiryProductSpuId)
                .filter(Objects::nonNull).toList();
        // 获取所有采购询价产品spu数据
        if (CollUtil.isNotEmpty(purInquiryProductIds)) {
            List<BizPurInquiryProductSpu> purInquiryProductSpus = purInquiryProductService.listByIds(purInquiryProductIds);
            if (CollUtil.isNotEmpty(purInquiryProductSpus)) {
                Map<Long, BizInquiryResult> updateMap = needUpdateInquiryResults.stream()
                        .collect(Collectors.toMap(BizInquiryResult::getPurInquiryProductSpuId,
                                Function.identity(), (old, now) -> old));
                purInquiryProductSpus.forEach(i -> {
                    if (updateMap.containsKey(i.getId())) {
                        BizInquiryResult updateInquiryResult = updateMap.get(i.getId());
                        i.setPdCnName(updateInquiryResult.getPdCnName());
                        i.setPdCnModel(updateInquiryResult.getPdCnModel());
                        i.setSpecsCnName(updateInquiryResult.getSpecsCnName());
                        i.setPdNumber(updateInquiryResult.getPdNumber());
                        i.setMeterUnitName(updateInquiryResult.getMeterUnitName());
                        i.setPdRemark(updateInquiryResult.getPdRemark());
                    }
                });
                purInquiryProductService.updateBatchById(purInquiryProductSpus);
            }
        }
    }

    private void updateInquiryResultData(List<BizSaleInquiryProduct> addAndEditProductList,
                                         List<BizInquiryResult> needUpdateInquiryResults,
                                         BizSaleInquirySheetVO inquirySheetVo) {
        Map<Long, BizSaleInquiryProduct> addAndEditProductMap = addAndEditProductList.stream()
                .filter(i -> Objects.nonNull(i.getId()))
                .collect(Collectors.toMap(BizSaleInquiryProduct::getId, Function.identity()));
        needUpdateInquiryResults.forEach(i -> {
            if (addAndEditProductMap.containsKey(i.getSaleInquiryProductId())) {
                BizSaleInquiryProduct addAndEditProduct = addAndEditProductMap.get(i.getSaleInquiryProductId());
                i.setPdCnName(addAndEditProduct.getPdCnName());
                i.setSpecsCnName(addAndEditProduct.getSpecsCnName());
                i.setPdCnModel(addAndEditProduct.getPdCnModel());
                i.setMeterUnitName(addAndEditProduct.getMeterUnitName());
                i.setPdNumber(addAndEditProduct.getPdNumber());
                i.setPdRemark(addAndEditProduct.getPdRemark());
                i.setSalePreparedBy(inquirySheetVo.getPreparedBy());
            }
        });
        bizInquiryResultService.updateBatchById(needUpdateInquiryResults);
    }

    /**
     * 销售询价单单据状态变更为已完成时的业务处理
     *
     * @param id 销售询价单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void sheetCompletedBusinessProcess(Long id) {
        /*
         * 查询销售询价单对应采购询价单内的所有产品对应的销售询价单
         */
        List<BizSaleInquirySheet> saleInquirySheets = baseMapper.querySaleInquiryBySaleInquiryId(id);
        if (CollUtil.isEmpty(saleInquirySheets)) {
            return;
        }

        // 根据采购询价单ID分组，判断每组中对应的销售询价单的单据状态是否为已完成
        // 如果都是已完成则更新采购询价单的状态为已完成
        // 如果有一个单据状态不是已完成则不更新采购询价单状态
        Map<Long, List<BizSaleInquirySheet>> dataMap = saleInquirySheets.stream()
                .filter(i -> Objects.nonNull(i.getPurInquiryId()))
                .collect(Collectors.groupingBy(BizSaleInquirySheet::getPurInquiryId));

        // 初始化需要变更为已完成的采购询价单ID集合
        Set<Long> purInquiryIds = new HashSet<>();
        dataMap.forEach((k, v) -> {
            if (CollUtil.isNotEmpty(v)
                    && v.stream().allMatch(i -> BizInquiryStatusEnum.COMPLETED.getValue().equals(i.getSheetStatus()))) {
                purInquiryIds.add(k);
            }
        });

        if (CollUtil.isNotEmpty(purInquiryIds)) {
            // 更改采购询价单状态为已完成
            purInquirySheetService.updatePurchaseInquirySheetStatus(purInquiryIds);
            // 将阶梯报价同步至产品档案
            purInquirySheetService.syncLadderPriceToPdArchive(purInquiryIds);
        }
    }

    private void receiveAndGroupMembersHandle(Long id, BizSaleInquirySheetVO inquirySheetVo, BizSaleInquirySheet saleInquirySheet) {
        List<Long> delReceivedList = inquirySheetVo.getDelReceivedList();
        List<Long> addReceivedList = inquirySheetVo.getAddReceivedList();

        // 更新接收人关联数据
        if (CollUtil.isNotEmpty(delReceivedList)) {
            receiveRelateMapper.deleteByUserId(id, delReceivedList);
        } else {
            delReceivedList = new ArrayList<>();
        }

        Set<Long> addReceivedSet = new HashSet<>(addReceivedList);
        insertReceiveRelateBatch(id, addReceivedSet);

        // 处理聊天群组人员信息
        Set<Long> delGroupMembers = new HashSet<>(delReceivedList);
        if (Objects.nonNull(saleInquirySheet.getPreparedBy())) {
            delGroupMembers.add(saleInquirySheet.getPreparedBy());
        }
        if (Objects.nonNull(saleInquirySheet.getCooperationBy())) {
            delGroupMembers.add(saleInquirySheet.getCooperationBy());
        }

        if (Objects.nonNull(inquirySheetVo.getCooperationBy())
                && !NumberConstants.LONG_ZERO.equals(inquirySheetVo.getCooperationBy())) {
            addReceivedSet.add(inquirySheetVo.getCooperationBy());
        }
        if (Objects.nonNull(inquirySheetVo.getPreparedBy())
                && !NumberConstants.LONG_ZERO.equals(inquirySheetVo.getPreparedBy())) {
            addReceivedSet.add(inquirySheetVo.getPreparedBy());
        }

        chatGroupService.changeGroupMembers(id, addReceivedSet, delGroupMembers);
    }


    /**
     * 根据id获取销售询价单信息
     *
     * @param id 销售询价单id
     * @return 销售询价单信息
     */
    public BizSaleInquirySheet getBizSaleInquirySheetById(Long id) {
        BizSaleInquirySheet saleInquirySheet = baseMapper.selectById(id);
        if (ObjectUtil.isNull(saleInquirySheet) || NormalDeleteEnum.DELETED.getKey().equals(saleInquirySheet.getDeleteFlag())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return saleInquirySheet;
    }


    /**
     * 批量新增询价单接收人关联信息
     *
     * @param id       询价单id
     * @param receives 接收人id集合
     */
    private void insertReceiveRelateBatch(Long id, Set<Long> receives) {
        if (CollUtil.isEmpty(receives)) {
            return;
        }
        List<BizSaleInquiryReceiveRelate> relateList = new ArrayList<>();
        Long tenantId = SecurityUtil.getUser().getTenantId();
        for (Long userId : receives) {
            BizSaleInquiryReceiveRelate relate = new BizSaleInquiryReceiveRelate();
            relate.setInquiryId(id);
            relate.setUserId(userId);
            relate.setTenantId(tenantId);
            relateList.add(relate);
        }
        receiveRelateMapper.insertReceiveBatch(relateList);
    }

    /**
     * 批量新增询价单接收人关联信息
     *
     * @param ids             销售询价单id集合
     * @param oldPurPrepareBy 要删除的采购询价单询价人
     * @param newPurPrepareBy 要新增的采购询价单询价人
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertReceiveRelateBatch(List<Long> ids, Long oldPurPrepareBy, Long newPurPrepareBy) {
        if (CollUtil.isEmpty(ids) || Objects.isNull(newPurPrepareBy)) {
            return;
        }

        if (Objects.isNull(oldPurPrepareBy)) {
            oldPurPrepareBy = newPurPrepareBy;
        }

        receiveRelateMapper.delete(new LambdaQueryWrapper<BizSaleInquiryReceiveRelate>()
                .in(BizSaleInquiryReceiveRelate::getInquiryId, ids)
                .in(BizSaleInquiryReceiveRelate::getUserId, List.of(oldPurPrepareBy, newPurPrepareBy)));

        List<BizSaleInquiryReceiveRelate> relateList = new ArrayList<>();
        Long tenantId = SecurityUtil.getUser().getOriginalUser().getTenantId();
        ids.forEach(i -> {
            BizSaleInquiryReceiveRelate relate = new BizSaleInquiryReceiveRelate();
            relate.setInquiryId(i);
            relate.setUserId(newPurPrepareBy);
            relate.setTenantId(tenantId);
            relateList.add(relate);
        });
        receiveRelateMapper.insertReceiveBatch(relateList);
    }

    private static void pushMessage(List<BizSaleInquiryProduct> sendMsgData, Set<Long> receiveUserIdSet, BizSaleInquirySheet saleInquirySheet) {
        if (CollUtil.isNotEmpty(sendMsgData) && CollUtil.isNotEmpty(receiveUserIdSet)) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(receiveUserIdSet);
            messagePushParam.setOrgId(saleInquirySheet.getOrgId());
            messagePushParam.setTenantId(saleInquirySheet.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{saleInquirySheet.getSheetCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(saleInquirySheet.getInquiryId(),
                    BizSourceBillTypeEnum.SALES_INQUIRY_SHEET, saleInquirySheet.getSheetCode(), saleInquirySheet.getCreateBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.SALE_INQUIRY_NEW_INQUIRY_TASK_MSG, messagePushParam);
        }
    }

    /**
     * 查询全部销售询价单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    public BaseResult<List<BizSaleInquirySheetPageVO>> findAll(BizSaleInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        List<BizSaleInquirySheetPageVO> sheetList = saleInquirySheetMapper.findList(sheetReqVo);
        return BaseResult.ofSuccess(sheetList);
    }

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 销售询价单详情信息
     */
    public BaseResult<BizSaleInquirySheetRespVo> findById(Long id) {
        // 获取基本数据信息
        BizSaleInquirySheetRespVo sheetRespVo = saleInquirySheetMapper.findById(id, SecurityUtil.getUser().getOriginalUser().getOrgId());
        if (ObjectUtil.isNull(sheetRespVo)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();

        // 设置客户可见度 判断用户是否询价人、询价人直属主管以及上级主管，是的话可见客户名称
        setCustomerVisibility(sheetRespVo, user);

        // 成交状态值匹配 客户类型值匹配
        setDealStatusOrCustomerType(sheetRespVo);

        BizChatGroup chatGroup = chatGroupService.selectChatGroupByBillId(id);
        if (Objects.nonNull(chatGroup)) {
            sheetRespVo.setChatGroupId(chatGroup.getGroupId());
        }

        // 获取询价产品信息
        List<BizSaleInquiryProduct> inquiryProducts = inquiryProductService.getProductsByInquiryId(id);
        // 获取销售询价单对应的询价结果
        List<BizInquiryResult> allInquiryResults = bizInquiryResultService.queryNewestInquiryResultBySaleInquiryId(id);

        // 询价产品信息处理
        inquiryProductInfoHandle(inquiryProducts, sheetRespVo, allInquiryResults);

        // 询价结果信息处理
        inquiryResultInfoHandle(allInquiryResults, sheetRespVo);

        // 查询附件信息
        sheetRespVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.SALE_INQUIRY_ORDER.getObjType()));
        return BaseResult.ofSuccess(sheetRespVo);
    }

    private void inquiryResultInfoHandle(List<BizInquiryResult> allInquiryResults, BizSaleInquirySheetRespVo sheetRespVo) {
        if (CollUtil.isNotEmpty(allInquiryResults)) {
            List<Long> purInquiryIds = allInquiryResults.stream().map(BizInquiryResult::getPurInquiryId).distinct().toList();
            List<Long> skuPdIds = allInquiryResults.stream().map(BizInquiryResult::getSkuPdId).filter(Objects::nonNull).distinct().toList();

            // 以采购询价单ID为key分组询价产品的阶梯报价信息
            Map<String, List<BizPurInquirySkuLadderPrice>> skuLadderPricesMap = new HashMap<>();
            if (CollUtil.isNotEmpty(skuPdIds)) {
                List<BizPurInquirySkuLadderPrice> skuLadderPrices = purInquirySkuLadderPriceService.getLadderPrices(purInquiryIds, skuPdIds);
                skuLadderPricesMap = skuLadderPrices.stream()
                        .collect(Collectors.groupingBy(s -> s.getPurInquiryId() + ":" + s.getSkuPdId()));
            }

            // 设置询价结果的阶梯报价信息
            for (BizInquiryResult i : allInquiryResults) {
                if (Objects.isNull(i.getSkuPdId())) {
                    continue;
                }
                String ladderPriceKey = i.getPurInquiryId() + ":" + i.getSkuPdId();
                if (CollUtil.isNotEmpty(skuLadderPricesMap) && skuLadderPricesMap.containsKey(ladderPriceKey)) {
                    i.setLadderPriceList(skuLadderPricesMap.get(i.getPurInquiryId() + ":" + i.getSkuPdId()));
                }
            }

            // 构建询价结果返回对象
            List<BizInquiryResultRespVO> inquiryResultRespVOs = new ArrayList<>();
            Map<Long, List<BizInquiryResult>> skuInquiryResultMap = allInquiryResults.stream()
                    .filter(i -> Objects.nonNull(i.getSaleInquiryProductId()))
                    .collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryProductId));
            skuInquiryResultMap.forEach((k, v) -> {
                if (CollUtil.isNotEmpty(v)) {
                    BizInquiryResultRespVO inquiryResultRespVO = new BizInquiryResultRespVO();
                    BizInquiryResult inquiryResult = v.get(0);
                    BeanUtils.copyProperties(inquiryResult, inquiryResultRespVO);
                    inquiryResultRespVO.setInquiryResults(v.stream().filter(i -> Objects.nonNull(i.getQuotationTime()))
                            .sorted(Comparator.comparing(BizInquiryResult::getQuotationTime).reversed()).toList());
                    inquiryResultRespVOs.add(inquiryResultRespVO);
                }
            });

            sheetRespVo.setInquiryResultRespVOS(inquiryResultRespVOs.stream()
                    .sorted(Comparator.comparing(BizInquiryResultRespVO::getQuotationTime).reversed()).toList());
            sheetRespVo.setQuotationTimes(allInquiryResults.size());
        }
    }

    private void inquiryProductInfoHandle(List<BizSaleInquiryProduct> inquiryProducts,
                                          BizSaleInquirySheetRespVo sheetRespVo,
                                          List<BizInquiryResult> allInquiryResults) {
        if (CollUtil.isNotEmpty(inquiryProducts)) {
            // 获取未建档询价产品对应的产品图片
            List<Long> tempFileObjIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getTempFileObjId).toList();
            List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                    FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
            Map<Long, BizFileResp> fileRespMap = bizFileResps.stream()
                    .collect(Collectors.toMap(BizFileResp::getObjId, Function.identity(), (v1, v2) -> v1));

            // 获取产品缩略图
            Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(inquiryProducts.stream()
                    .map(BizSaleInquiryProduct::getPdId).filter(Objects::nonNull).toList());

            Map<Long, List<BizInquiryResult>> skuInquiryResultMap = allInquiryResults.stream()
                    .filter(i -> Objects.nonNull(i.getSaleInquiryProductId()))
                    .collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryProductId));

            inquiryProducts.forEach(i -> {
                // 设置产品图片
                if (Objects.nonNull(i.getTempFileObjId()) && fileRespMap.containsKey(i.getTempFileObjId())) {
                    i.setFileResp(fileRespMap.get(i.getTempFileObjId()));
                }
                if (Objects.nonNull(i.getPdId()) && longStringMap.containsKey(i.getPdId())) {
                    i.setPdMainPath(longStringMap.get(i.getPdId()));
                }
                if (skuInquiryResultMap.containsKey(i.getId())) {
                    i.setInquiryResults(skuInquiryResultMap.get(i.getId()));
                }
            });
            sheetRespVo.setInquiryProductList(inquiryProducts);
        }
    }

    private void setCustomerVisibility(BizSaleInquirySheetRespVo sheetRespVo, SecurityUserInfo user) {
        List<Long> userIds = new ArrayList<>();
        userIds.add(sheetRespVo.getPreparedBy());
        // 递归直属主管、分数主管、总经理
        Set<Long> users = userQueryService.selectUserAllLeaderAndGeneralManager(sheetRespVo.getPreparedBy(), user.getOrgId());
        if (CollUtil.isNotEmpty(users)) {
            userIds.addAll(users);
        }

        // 查询客户分管人
        List<CrmChargeUserVo> chargeUsers = chargeUserService.getCrmChargeUserByCustomIds(CollUtil.toList(sheetRespVo.getCustomerId()));
        if (CollUtil.isNotEmpty(chargeUsers)) {
            List<Long> crmChargeUserIds = chargeUsers.stream().map(CrmChargeUserVo::getUserId).toList();
            userIds.addAll(crmChargeUserIds);
        }
        if (CollUtil.contains(userIds, user.getUserId())) {
            sheetRespVo.setLookCustomerName(true);
        } else {
            sheetRespVo.setLookCustomerName(false);
            sheetRespVo.setCustomerName(CUSTOMER_NAME);
        }

        if (Objects.nonNull(sheetRespVo.getCooperationBy())) {
            SysUser cooperation = userQueryService.getUserById(sheetRespVo.getCooperationBy());
            if (Objects.nonNull(cooperation)) {
                sheetRespVo.setCooperationName(cooperation.getRealName());
            }
        }
    }

    /**
     * 成交状态值匹配
     *
     * @param sheetRespVo 销售询价单详情信息
     */
    private void setDealStatusOrCustomerType(BizSaleInquirySheetRespVo sheetRespVo) {
        // 客户成交状态
        Map<String, String> crmDealStatus = dictDataService.getDictMap(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        sheetRespVo.setDealStatusName(crmDealStatus.getOrDefault(sheetRespVo.getDealStatus(), null));

        // 客户客户类型
        Map<String, String> crmCustomerType = dictDataService.getDictMap(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        sheetRespVo.setCustomerTypeName(crmCustomerType.getOrDefault(sheetRespVo.getDealStatus(), null));
    }

    public BaseResult<List<DownListVo>> enquirers(BizSaleInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setUserId(user.getUserId());
        sheetReqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> enquirers = baseMapper.enquirers(sheetReqVo);
        if (CollUtil.isNotEmpty(enquirers)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String value = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
            enquirers.forEach(i -> {
                if (CommonConstants.SYSTEM_BY.equals(i.getId())) {
                    i.setValue(value);
                }
            });
        }
        return BaseResult.ofSuccess(enquirers);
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
        List<BizSaleInquirySheet> manages = this.list(new LambdaQueryWrapper<BizSaleInquirySheet>()
                .in(BizSaleInquirySheet::getInquiryId, ids));
        for (BizSaleInquirySheet info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSheetCode());
            model.setObjId(info.getInquiryId());
            codes.add(model);
        }
        return codes;
    }

    public BaseResult<BizSaleInquirySheetAuthorityRespVo> currentPersonEditAuthority(Long id) {
        BizSaleInquirySheetRespVo sheetRespVo = saleInquirySheetMapper.findById(id, SecurityUtil.getUser().getOriginalUser().getOrgId());
        if (ObjectUtil.isNull(sheetRespVo)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizSaleInquirySheetAuthorityRespVo respVo = new BizSaleInquirySheetAuthorityRespVo();
        Long inquiryUserId = sheetRespVo.getPreparedBy();
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> leaderIds = userQueryService.selectUserLeader(inquiryUserId, user.getOrgId());
        if (leaderIds.contains(user.getUserId()) || user.isOrgGeneralManager()) {
            respVo.setInquiryAuthority(Boolean.TRUE);
        }

        List<BizSaleInquirySheetReceiveRespVo> receivedByList = sheetRespVo.getReceivedByList();
        if (CollUtil.isNotEmpty(receivedByList)) {
            List<Long> receivedUserIds = receivedByList.stream().map(BizSaleInquirySheetReceiveRespVo::getUserId).toList();
            Set<Long> receivedUserAndLeaderIds = userQueryService.selectUsersLeader(receivedUserIds, user.getOrgId());
            if (receivedUserAndLeaderIds.contains(user.getUserId()) || user.isOrgGeneralManager()) {
                respVo.setReceivedAuthority(Boolean.TRUE);
            }
        }

        return BaseResult.ofSuccess(respVo);
    }


//    /** todo 运行两个周天 没问题删除 袁野
//     * 生成采购询价单
//     *
//     * @param inquiryId 销售询价单id
//     * @return 是否成功
//     */
//    @Transactional(rollbackFor = Exception.class)
//    public BaseResult<Boolean> generationPurchaseInquiry(Long inquiryId) {
//        BizSaleInquirySheet saleInquirySheet = getBizSaleInquirySheetById(inquiryId);
//        // 如果咨询状态已结束，无法生成采购询价单
//        if (BizInquiryStatusEnum.COMPLETED.getValue().equals(saleInquirySheet.getSheetStatus())) {
//            return BaseResult.ofFail("咨询状态已结束，无法生成采购询价单");
//        }
//        // 组装采购询价单数据
//        List<BizSaleInquiryProduct> inquiryProducts = inquiryProductService.getProductsByInquiryId(inquiryId);
//        purInquirySheetService.generationPurchaseInquiry(saleInquirySheet, inquiryProducts);
//        return BaseResult.ofSuccess();
//    }

    /**
     * 获取关联订单
     *
     * @param inquiryId 销售询价单id
     * @return 是否成功
     */
    public BaseResult<List<BizPurInquirySheet>> getRelationPurchaseInquiry(Long inquiryId) {
        return BaseResult.ofSuccess(purInquirySheetService.getPurInquirySheetBySourceOrderId(inquiryId));
    }


    /**
     * 新增关联附件
     *
     * @param id             销售询价单id
     * @param inquirySheetVo 修改参数实体类
     * @return 是否成功
     */
    public Boolean addRelationFile(Long id, BizSaleInquirySheetVO inquirySheetVo) {
        // 校验
        getBizSaleInquirySheetById(id);
        //修改销售询价单附件信息
        return sysFileService.updateFileRelated(inquirySheetVo.getFileReq(), id);
    }

    public List<DownListVo> funnelCooperation(BizSaleInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setUserId(user.getUserId());
        sheetReqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> funnelCooperation = baseMapper.funnelCooperation(sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String value = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        if (CollUtil.isNotEmpty(funnelCooperation)) {
            funnelCooperation.forEach(i -> {
                if (CommonConstants.ZERO_LONG.equals(i.getId())) {
                    i.setValue(value);
                }
            });
        }
        return funnelCooperation;
    }

    /**
     * 分页查询销售询价单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    public BaseResult<Page<BizSaleInquirySheetPageVO>> findList(BizSaleInquirySheetReqVo sheetReqVo) {
        Page<BizSaleInquirySheetPageVO> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        Page<BizSaleInquirySheetPageVO> iPage = saleInquirySheetMapper.findList(page, sheetReqVo);
        List<BizSaleInquirySheetPageVO> records = iPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(iPage);
        }

        Set<Long> userAsLeader = userQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        SysUser generalManager = userQueryService.selectOrgGeneralManager(user.getOrgId());

        // 客户客户类型
        Map<String, String> crmCustomerType = dictDataService.getDictMap(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        Locale locale = UserLocaleContextHolder.getLocale();

        records.forEach(r -> {
            if (Objects.nonNull(r.getCreateBy()) && CommonConstants.SYSTEM_BY.equals(r.getCreateBy())) {
                r.setCreatorName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
            if (Objects.nonNull(r.getCustomerType()) && crmCustomerType.containsKey(r.getCustomerType())) {
                r.setCustomerTypeName(crmCustomerType.get(r.getCustomerType()));
            }
            if (user.getUserId().equals(r.getPreparedBy())) {
                return;
            }
            if (Objects.nonNull(generalManager) && Objects.equals(user.getUserId(), generalManager.getUserId())) {
                return;
            }
            if (CharSequenceUtil.isNotBlank(r.getChargeUserIds()) && r.getChargeUserIds().contains(user.getUserId().toString())) {
                return;
            }
            if (!userAsLeader.contains(r.getPreparedBy())) {
                r.setCustomerName(CUSTOMER_NAME);
                r.setJumpToCustomer(Boolean.FALSE);
            }
        });
        return BaseResult.ofSuccess(iPage);
    }

    public List<DownListVo> funnelCustomerManager(BizSaleInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setUserId(user.getUserId());
        sheetReqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> funnel = baseMapper.funnelCustomerManager(sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        funnel.forEach(downListVo -> {
            if (Objects.equals(downListVo.getId(), NumberConstants.LONG_ZERO)) {
                downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return funnel.stream().filter(Objects::nonNull).toList();
    }

    public BaseResult<Object> updateBatchCoordinator(BizSaleInquiryCoordinatorReqVo reqVo) {
        List<Long> saleInquiryIds = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            saleInquiryIds.addAll(reqVo.getOrderIds());
        } else {
            BizSaleInquirySheetReqVo sheetReqVo = reqVo.getReqVo();
            SecurityUserInfo user = SecurityUtil.getUser();
            sheetReqVo.setOrgId(user.getOrgId());
            sheetReqVo.setUserId(user.getUserId());
            if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
                sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
            }
            List<BizSaleInquirySheetPageVO> saleInquirySheets = baseMapper.findList(sheetReqVo);
            List<Long> orderIds = saleInquirySheets.stream().map(BizSaleInquirySheetPageVO::getInquiryId).toList();
            saleInquiryIds.addAll(orderIds);
        }
        if (CollUtil.isEmpty(saleInquiryIds)) {
            return BaseResult.ofSuccess();
        }

        List<BizSaleInquirySheet> saleInquirySheets = listByIds(saleInquiryIds);
        // 查询需要更改协作人询价单的所有聊天群组
        List<BizChatGroup> chatGroups = chatGroupService.list(new LambdaQueryWrapper<BizChatGroup>()
                .in(BizChatGroup::getBillId, saleInquiryIds));
        // 构建Map key:询价单id value:群组id
        Map<Long, Long> chatGroupMap = chatGroups.stream().collect(Collectors.toMap(BizChatGroup::getBillId, BizChatGroup::getGroupId));

        // 给每个询价单设置聊天群组ID
        saleInquirySheets.forEach(i -> {
            if (chatGroupMap.containsKey(i.getInquiryId())) {
                i.setChatGroupId(chatGroupMap.get(i.getInquiryId()));
            }
        });
        // 查询聊天群组所有成员
        List<Long> groupIds = chatGroups.stream().map(BizChatGroup::getGroupId).toList();
        List<BizChatMember> chatMembers = chatMemberService.list(new LambdaQueryWrapper<BizChatMember>().in(BizChatMember::getGroupId, groupIds));
        Map<Long, List<BizChatMember>> chatMembersMap = chatMembers.stream().collect(Collectors.groupingBy(BizChatMember::getGroupId));

        List<BizChatMember> changeChatMember = new ArrayList<>();
        saleInquirySheets.forEach(i -> {
            if (chatMembersMap.containsKey(i.getChatGroupId())) {
                List<BizChatMember> bizChatMembers = chatMembersMap.get(i.getChatGroupId());
                bizChatMembers.forEach(j -> {
                    if (j.getUserId().equals(i.getCooperationBy())) {
                        j.setIsRemove(Boolean.TRUE);
                        j.setDeleteFlag(1);
                        changeChatMember.add(j);
                        BizChatMember chatMember = new BizChatMember();
                        chatMember.setUserId(reqVo.getCooperationBy());
                        chatMember.setGroupId(i.getChatGroupId());
                        chatMember.setIsRemove(Boolean.FALSE);
                        chatMember.setOrgId(i.getOrgId());
                        changeChatMember.add(chatMember);
                    }
                });
            }
        });
        chatMemberService.saveOrUpdateBatch(changeChatMember);

        return QuickSqlUtil.updateBatchCoordinator(baseMapper, saleInquiryIds, reqVo.getCooperationBy(),
                ColumnUtil.getFieldNameToUnderlineCase(BizSaleInquirySheet::getInquiryId));
    }

    @OperationPermissionCheck(objClass = BizSaleInquirySheet.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revocation(Long id) {
        BizSaleInquirySheet saleInquirySheet = getById(id);
        if (ObjectUtil.isNull(saleInquirySheet)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 撤回变更单据状态为咨询中
        LambdaUpdateWrapper<BizSaleInquirySheet> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(BizSaleInquirySheet::getSheetStatus, BizInquiryStatusEnum.CONSULTING.getValue());
        updateWrapper.eq(BizSaleInquirySheet::getInquiryId, id);
        update(updateWrapper);

        // 将对应采购询价单的单据状态修改为未完成
        // 获取对应的所有采购询价单ID
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = inquiryProductService.listBySaleInquiryId(id);
        List<Long> purInquiryIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getPurInquiryId)
                .filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(purInquiryIds)) {
            purInquirySheetService.updatePurInquiryStatusByIds(purInquiryIds, BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        return BaseResult.ofSuccess();
    }

    @OperationPermissionCheck(objClass = BizSaleInquirySheet.class, ids = "#reqVO.saleInquiryId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> enquiry(BizSaleInquiryAgainReqVO reqVO) {
        // 获取销售询价单信息
        Long saleInquiryId = reqVO.getSaleInquiryId();
        BizSaleInquirySheet saleInquirySheet = getById(saleInquiryId);
        if (Objects.isNull(saleInquirySheet)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 获取需要报价的产品信息
        List<Long> saleInquiryProductIds = reqVO.getSaleInquiryProductIds();
        List<BizSaleInquiryProduct> saleInquiryProducts = inquiryProductService.getProductsByIds(saleInquiryProductIds);
        if (CollUtil.isEmpty(saleInquiryProducts)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 过滤出未生成采购询价单的产品，未生成的询价需要进入待询价列表
        List<BizSaleInquiryProduct> unGeneratePurProducts = saleInquiryProducts.stream()
                .filter(i -> Boolean.FALSE.equals(i.getIsGeneratePurInquiry())).toList();

        // 筛选出需要发送消息的数据
        // 获取当前单据的接收人
        List<Long> receiveUserIds = receiveRelateMapper.listReceiveUserIdByInquiryId(saleInquiryId);
        Set<Long> receiveUserIdSet = new HashSet<>(receiveUserIds);

        // 获取对应已询价产品的采购负责人
        List<BizTodoInquiryPurPrepared> todoInquiryPurPreparedList = bizTodoInquiryPurPreparedService
                .listBySaleInquiryProductIds(saleInquiryProductIds);
        Map<Long, List<BizTodoInquiryPurPrepared>> todoPurPreparedMap = todoInquiryPurPreparedList.stream()
                .collect(Collectors.groupingBy(BizTodoInquiryPurPrepared::getSaleInquiryProductId));

        List<BizSaleInquiryProduct> sendMsgData = unGeneratePurProducts.stream().filter(i -> {
            if (Boolean.FALSE.equals(i.getIsInquiry())) {
                return true;
            }
            if (Boolean.FALSE.equals(i.getIsAllot()) && CollUtil.isNotEmpty(receiveUserIdSet)) {
                if (todoPurPreparedMap.containsKey(i.getId())) {
                    List<BizTodoInquiryPurPrepared> todoInquiryPurPrepareds = todoPurPreparedMap.get(i.getId());
                    Set<Long> prepareds = todoInquiryPurPrepareds.stream().map(BizTodoInquiryPurPrepared::getPreparedBy)
                            .filter(Objects::nonNull).collect(Collectors.toSet());
                    return prepareds.size() != receiveUserIdSet.size() || !receiveUserIdSet.containsAll(prepareds);
                } else {
                    return true;
                }
            }
            return false;
        }).toList();
        pushMessage(sendMsgData, receiveUserIdSet, saleInquirySheet);

        List<BizInquiryResult> updateById = new ArrayList<>();
        List<BizPurInquiryProductSpu> updatePdInfoById = new ArrayList<>();
        // 需要更新报价状态的采购询价单ID集合
        List<Long> noQuoted = new ArrayList<>();
        List<Long> partialQuoted = new ArrayList<>();
        // 待询价列表采购询价人关联信息
        List<BizTodoInquiryPurPrepared> todoInquiryPurPrepareds = new ArrayList<>();

        if (CollUtil.isEmpty(unGeneratePurProducts)) {
            // 如果所有产品都生成了采购询价单，则更新对应的采购询价单、询价结果信息
            generatedPurInquiryDataHandle(saleInquiryProducts, saleInquiryId, updatePdInfoById, updateById, noQuoted, partialQuoted);
        } else {
            // 更新未生成采购询价单的产品 isInquiry = true
            List<Long> unGeneratePurInquiryProductIds = unGeneratePurProducts.stream().map(BizSaleInquiryProduct::getId).toList();
            inquiryProductService.update(new LambdaUpdateWrapper<BizSaleInquiryProduct>()
                    .set(BizSaleInquiryProduct::getIsInquiry, Boolean.TRUE)
                    .in(BizSaleInquiryProduct::getId, unGeneratePurInquiryProductIds));
            // 填充接收人进待询价列表的采购询价人字段里
            // 查询销售询价单的接收人
            List<BizSaleInquiryProduct> noAllotData = unGeneratePurProducts.stream()
                    .filter(i -> Boolean.FALSE.equals(i.getIsAllot())).toList();
            if (CollUtil.isNotEmpty(noAllotData) && CollUtil.isNotEmpty(receiveUserIdSet)) {
                // 先删除原采购负责人
                List<Long> noAllotDataIds = noAllotData.stream().map(BizSaleInquiryProduct::getId).toList();
                bizTodoInquiryPurPreparedService.deleteBySaleInquiryProductIds(noAllotDataIds);
                // 构建新增采购负责人对象
                noAllotData.forEach(i -> receiveUserIdSet.forEach(j -> {
                    BizTodoInquiryPurPrepared todoInquiryPurPrepared = new BizTodoInquiryPurPrepared();
                    todoInquiryPurPrepared.setSaleInquiryProductId(i.getId());
                    todoInquiryPurPrepared.setPreparedBy(j);
                    todoInquiryPurPrepared.setTenantId(i.getTenantId());
                    todoInquiryPurPrepareds.add(todoInquiryPurPrepared);
                }));
            }

            // 更新已生成采购询价单的产品信息
            List<BizSaleInquiryProduct> generatedPurProducts = saleInquiryProducts.stream()
                    .filter(i -> Boolean.TRUE.equals(i.getIsGeneratePurInquiry())).toList();
            if (CollUtil.isNotEmpty(generatedPurProducts)) {
                generatedPurInquiryDataHandle(generatedPurProducts, saleInquiryId, updatePdInfoById, updateById, noQuoted, partialQuoted);
            }
        }

        if (CollUtil.isNotEmpty(updateById)) {
            bizInquiryResultService.updateBatchById(updateById);
        }
        if (CollUtil.isNotEmpty(updatePdInfoById)) {
            purInquiryProductService.updateBatchById(updatePdInfoById);
        }
        // 更新采购询价单的报价状态
        if (CollUtil.isNotEmpty(noQuoted)) {
            purInquirySheetService.updateQuotedStatusByPurInquiryIds(noQuoted, BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue());
        }
        if (CollUtil.isNotEmpty(partialQuoted)) {
            purInquirySheetService.updateQuotedStatusByPurInquiryIds(partialQuoted, BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue());
        }
        // 更新待询价列表采购询价人关联信息
        if (CollUtil.isNotEmpty(todoInquiryPurPrepareds)) {
            bizTodoInquiryPurPreparedService.saveBatch(todoInquiryPurPrepareds);
        }

        inquiryProductService.update(new LambdaUpdateWrapper<BizSaleInquiryProduct>()
                .set(BizSaleInquiryProduct::getInquiryTime, new Date())
                .in(BizSaleInquiryProduct::getId, saleInquiryProductIds));

        // 更新更新时间
        update(new LambdaUpdateWrapper<BizSaleInquirySheet>()
                .set(BizSaleInquirySheet::getUpdateTime, new Date())
                .eq(BizSaleInquirySheet::getInquiryId, saleInquiryId));
        return BaseResult.ofSuccess();
    }

    public List<DownListVo> funnelCreator(BizSaleInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setUserId(user.getUserId());
        sheetReqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> funnelCreator = baseMapper.funnelCreator(sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(funnelCreator)) {
            funnelCreator.forEach(i -> {
                if (CommonConstants.ZERO_LONG.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
            });
        }
        return funnelCreator;
    }

    private void generatedPurInquiryDataHandle(List<BizSaleInquiryProduct> saleInquiryProducts,
                                               Long saleInquiryId,
                                               List<BizPurInquiryProductSpu> updatePdInfoById,
                                               List<BizInquiryResult> updateById,
                                               List<Long> noQuoted,
                                               List<Long> partialQuoted) {
        // 查询所有对应的采购询价单产品信息
        List<Long> purInquiryProductIds = saleInquiryProducts.stream().map(BizSaleInquiryProduct::getPurInquiryProductSpuId)
                .filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(purInquiryProductIds)) {
            log.error(">>> 没有找到对应的采购询价单产品，请联系管理员，销售询价单ID：{}", saleInquiryId);
            return;
        }

        List<BizPurInquiryProductSpu> purInquiryProductSpus = purInquiryProductService.listByPurInquiryProductSpuIds(purInquiryProductIds);
        if (CollUtil.isEmpty(purInquiryProductSpus)) {
            log.error(">>> 采购询价单询价产品丢失，请联系管理员，销售询价单ID：{}", saleInquiryId);
            return;
        }

        // 更新采购询价单的产品信息及报价标识
        Map<Long, BizSaleInquiryProduct> inquiryProductMap = saleInquiryProducts.stream()
                .collect(Collectors.toMap(BizSaleInquiryProduct::getId, Function.identity(), (k1, k2) -> k1));
        purInquiryProductSpus.forEach(i -> {
            i.setIsQuoted(Boolean.FALSE);
            if (inquiryProductMap.containsKey(i.getSaleInquiryProductId())) {
                BizSaleInquiryProduct bizSaleInquiryProduct = inquiryProductMap.get(i.getSaleInquiryProductId());
                i.setPdCnName(bizSaleInquiryProduct.getPdCnName());
                i.setPdCnModel(bizSaleInquiryProduct.getPdCnModel());
                i.setSpecsCnName(bizSaleInquiryProduct.getSpecsCnName());
                i.setPdNumber(bizSaleInquiryProduct.getPdNumber());
                i.setPdRemark(bizSaleInquiryProduct.getPdRemark());
                i.setMeterUnitName(bizSaleInquiryProduct.getMeterUnitName());
            }
        });
        updatePdInfoById.addAll(purInquiryProductSpus);

        // 获取产品对应的所有采购询价单ID
        List<Long> purInquiryIds = saleInquiryProducts.stream().map(BizSaleInquiryProduct::getPurInquiryId).filter(Objects::nonNull).toList();
        // 查询采购询价单对应的所有报价产品信息
        List<BizPurInquiryProductSpu> purInquiryProductSpuList = purInquiryProductService.listByPurInquiryIds(purInquiryIds);
        // 根据采购询价单ID分组，每组只要有一个已报价产品，则更新单据报价状态为部分报价，如果一个都没有则更新为未报价
        Map<Long, List<BizPurInquiryProductSpu>> pdSpuMap = purInquiryProductSpuList.stream()
                .filter(i -> !purInquiryProductIds.contains(i.getId()))
                .collect(Collectors.groupingBy(BizPurInquiryProductSpu::getInquiryId));
        if (CollUtil.isNotEmpty(pdSpuMap)) {
            pdSpuMap.forEach((k, v) -> {
                if (v.stream().anyMatch(BizPurInquiryProductSpu::getIsQuoted)) {
                    partialQuoted.add(k);
                } else {
                    noQuoted.add(k);
                }
            });
        } else {
            List<Long> noQuotedPurInquiryIds = purInquiryProductSpus.stream().map(BizPurInquiryProductSpu::getInquiryId).filter(Objects::nonNull).toList();
            noQuoted.addAll(noQuotedPurInquiryIds);
        }

        // 查询对应的询价结果信息, 更新询价结果中的产品信息
        List<BizInquiryResult> inquiryResults = bizInquiryResultService.queryAllByPurInquiryProductSpuIds(purInquiryProductIds);
        if (CollUtil.isNotEmpty(inquiryResults)) {
            inquiryResults.forEach(i -> {
                if (inquiryProductMap.containsKey(i.getSaleInquiryProductId())) {
                    BizSaleInquiryProduct bizSaleInquiryProduct = inquiryProductMap.get(i.getSaleInquiryProductId());
                    i.setPdCnName(bizSaleInquiryProduct.getPdCnName());
                    i.setPdCnModel(bizSaleInquiryProduct.getPdCnModel());
                    i.setSpecsCnName(bizSaleInquiryProduct.getSpecsCnName());
                    i.setPdNumber(bizSaleInquiryProduct.getPdNumber());
                    i.setMeterUnitName(bizSaleInquiryProduct.getMeterUnitName());
                    updateById.add(i);
                }
            });
        }
    }

    /**
     * 生成报价单产品选择
     *
     * @param id 销售询价单id
     * @return {@link BaseResult }<{@link List }<{@link BizSaleInquiryProduct }>>
     */
    public BaseResult<List<BizInquiryResultRespVO>> generateQuotationProductOption(Long id) {
        getBizSaleInquirySheetById(id);

        // 查询最新的询价结果
        List<BizInquiryResult> inquiryResults = bizInquiryResultService.queryNewestInquiryResultBySaleInquiryId(id);
        if (CollUtil.isEmpty(inquiryResults)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        List<Long> purInquiryIds = inquiryResults.stream().map(BizInquiryResult::getPurInquiryId).distinct().collect(Collectors.toList());
        List<Long> skuPdIds = inquiryResults.stream().map(BizInquiryResult::getSkuPdId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<String, List<BizPurInquirySkuLadderPrice>> skuLadderPricesMap = new HashMap<>();
        if (CollUtil.isNotEmpty(skuPdIds)) {
            List<BizPurInquirySkuLadderPrice> skuLadderPrices = purInquirySkuLadderPriceService.getLadderPrices(purInquiryIds, skuPdIds);
            skuLadderPricesMap = skuLadderPrices.stream()
                    .collect(Collectors.groupingBy(s -> s.getPurInquiryId() + ":" + s.getSkuPdId()));
        }

        for (BizInquiryResult i : inquiryResults) {
            if (Objects.isNull(i.getSkuPdId())) {
                continue;
            }
            String key = i.getPurInquiryId() + ":" + i.getSkuPdId();
            if (CollUtil.isNotEmpty(skuLadderPricesMap) && skuLadderPricesMap.containsKey(key)) {
                i.setLadderPriceList(skuLadderPricesMap.get(i.getPurInquiryId() + ":" + i.getSkuPdId()));
            }
        }

        // 有产品编码的根据产品编码分组
        Map<String, List<BizInquiryResult>> existPdCodeMap = inquiryResults.stream()
                .filter(i -> CharSequenceUtil.isNotBlank(i.getPdCode()))
                .collect(Collectors.groupingBy(BizInquiryResult::getPdCode));

        List<BizInquiryResultRespVO> inquiryResultRespVOs = new ArrayList<>();
        existPdCodeMap.forEach((k, v) -> {
            if (CollUtil.isNotEmpty(v)) {
                // 根据报价时间倒叙排列
                v = v.stream().sorted(Comparator.comparing(BizInquiryResult::getQuotationTime).reversed()).collect(Collectors.toList());
                BizInquiryResultRespVO inquiryResultRespVO = new BizInquiryResultRespVO();
                BizInquiryResult inquiryResult = v.get(0);
                BeanUtils.copyProperties(inquiryResult, inquiryResultRespVO);
                inquiryResultRespVO.setInquiryId(id);
                inquiryResultRespVO.setInquiryResults(v);
                inquiryResultRespVOs.add(inquiryResultRespVO);
            }
        });

        return BaseResult.ofSuccess(inquiryResultRespVOs);
    }

    /**
     * 生成销售报价单
     *
     * @param inquiryProducts
     * @return 是否成功
     */
    public BaseResult<BizGenerateSaleQuotationVo> generationSaleQuotation(List<BizSaleInquiryProduct> inquiryProducts) {
        if (CollUtil.isEmpty(inquiryProducts)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long inquiryId = inquiryProducts.get(0).getInquiryId();
        BizSaleInquirySheet saleInquirySheet = getBizSaleInquirySheetById(inquiryId);
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        // 组装报价单基本数据
        BizGenerateSaleQuotationVo generateSaleQuotationVo = new BizGenerateSaleQuotationVo();
        generateSaleQuotationVo.setId(IdWorker.getId());
        generateSaleQuotationVo.setSourceOrderId(inquiryId);
        generateSaleQuotationVo.setSourceOrderCode(saleInquirySheet.getSheetCode());
        Long customerId = saleInquirySheet.getCustomerId();
        generateSaleQuotationVo.setCustomerId(customerId);
        CrmCustomerBase crmCustomerBase = crmCustomerBaseService.getBaseMapper().selectByPrimaryKey(customerId);
        generateSaleQuotationVo.setCustomerName(crmCustomerBase.getCustomerName());
        generateSaleQuotationVo.setCustomerCode(crmCustomerBase.getCustomerCode());
        CrmCustomerDetailRespVo customerDetail = crmCustomerDetailService.getCustomerDetailByCustomerId(customerId);
        generateSaleQuotationVo.setCountryName(customerDetail.getCountryName());
        generateSaleQuotationVo.setDeliveryDate(saleInquirySheet.getLeadTime());
        generateSaleQuotationVo.setPreparedBy(originalUser.getUserId());
        generateSaleQuotationVo.setPreparedName(originalUser.getRealName());
        // 组装报价单产品数据
        List<Long> pdIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getPdId).distinct().collect(Collectors.toList());
        // 获取产品信息
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setOrgId(originalUser.getOrgId());
        productPageSelVo.setPdIds(pdIds);
        List<ProductSpuListResp> pdProducts = pdInfoSpuService.getBaseMapper().findPdSpuPage(productPageSelVo);
        if (CollUtil.isEmpty(pdProducts)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        Map<Long, ProductSpuListResp> pdProductMap = pdProducts.stream().collect(Collectors.toMap(ProductSpuListResp::getPdId, Function.identity(), (k1, k2) -> k1));
        List<BizSaleQuotationProduct> quotationProducts = new ArrayList<>();
        for (BizSaleInquiryProduct inquiryProduct : inquiryProducts) {
            if (!pdProductMap.containsKey(inquiryProduct.getPdId())) {
                return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
            }
            ProductSpuListResp productSpuListResp = pdProductMap.get(inquiryProduct.getPdId());
            BizSaleQuotationProduct saleQuotationProduct = new BizSaleQuotationProduct();
            BeanUtil.copyProperties(productSpuListResp, saleQuotationProduct);
            // 获取指导价
            List<BizInquiryResult> inquiryResultList = inquiryProduct.getInquiryResults();
            if (CollUtil.isNotEmpty(inquiryResultList)) {
                BizInquiryResult bizInquiryResult = inquiryResultList.get(0);
                // 阶段价格
                List<BizPurInquirySkuLadderPrice> ladderPriceList = bizInquiryResult.getLadderPriceList();
                if (CollUtil.isEmpty(ladderPriceList)) {
                    saleQuotationProduct.setUnitPrice(bizInquiryResult.getSaleGuidancePrice());
                } else {
                    BizPurInquirySkuLadderPrice bizPurInquirySkuLadderPrice = ladderPriceList.get(0);
                    saleQuotationProduct.setUnitPrice(bizPurInquirySkuLadderPrice.getSaleUnitPrice());
                }
            }
            if (CharSequenceUtil.isNotBlank(inquiryProduct.getPdNumber())) {
                saleQuotationProduct.setPdNum(new BigDecimal(inquiryProduct.getPdNumber()));
            }
            saleQuotationProduct.setLineNum(inquiryProduct.getSerialNum());
            quotationProducts.add(saleQuotationProduct);
        }
        generateSaleQuotationVo.setQuotationProducts(quotationProducts);
        return BaseResult.ofSuccess(generateSaleQuotationVo);
    }

    public BaseResult<List<BizSaleInquiryProduct>> viewProductArchiveInquiryResult(Long id, Long pdId) {
        // 获取已报价的询价结果
        List<BizInquiryResult> inquiryResults = bizInquiryResultService.listQuotedBySaleInquiryIdAndPdId(id, pdId);

        // 获取询价产品信息
        List<BizSaleInquiryProduct> inquiryProducts = inquiryProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                        .eq(BizSaleInquiryProduct::getInquiryId, id)
                        .eq(BizSaleInquiryProduct::getPdId, pdId));
        if (CollUtil.isNotEmpty(inquiryProducts)) {
            // 查询阶梯报价
            List<Long> purInquiryIds = inquiryResults.stream().map(BizInquiryResult::getPurInquiryId).distinct().collect(Collectors.toList());
            List<Long> skuPdIds = inquiryResults.stream().map(BizInquiryResult::getSkuPdId).distinct().collect(Collectors.toList());
            if (CollUtil.isEmpty(skuPdIds)) {
                return BaseResult.ofSuccess(inquiryProducts);
            }
            List<BizPurInquirySkuLadderPrice> skuLadderPrices = purInquirySkuLadderPriceService.getLadderPrices(purInquiryIds, skuPdIds);
            Map<String, List<BizPurInquirySkuLadderPrice>> skuLadderPricesMap = skuLadderPrices.stream()
                    .collect(Collectors.groupingBy(s -> s.getPurInquiryId() + ":" + s.getSkuPdId()));
            Map<Long, List<BizInquiryResult>> inquiryResultMap = inquiryResults.stream()
                    .peek(i -> {
                        String key = i.getPurInquiryId() + ":" + i.getSkuPdId();
                        if (skuLadderPricesMap.containsKey(key)) {
                            i.setLadderPriceList(skuLadderPricesMap.get(i.getPurInquiryId() + ":" + i.getSkuPdId()));
                        }
                    }).collect(Collectors.groupingBy(BizInquiryResult::getPdId));

            List<BizSaleInquiryProduct> currentPdInfo = inquiryProducts.stream().filter(i -> pdId.equals(i.getPdId())).toList();
            currentPdInfo.forEach(i -> i.setInquiryResults(inquiryResultMap.get(i.getPdId())));
            return BaseResult.ofSuccess(currentPdInfo);
        }
        return BaseResult.ofSuccess(inquiryProducts);
    }

    /**
     * 查看关联单据按钮
     *
     * @param id 销售询价单ID
     * @return 关联单据列表
     */
    public BaseResult<List<BizPurInquirySheet>> viewRelatedOrder(Long id) {
        // 查询已生成采购询价单的采购询价单ID
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = inquiryProductService.listBySaleInquiryId(id);
        if (CollUtil.isEmpty(bizSaleInquiryProducts)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        List<Long> purInquiryIds = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getPurInquiryId).distinct().toList();
        List<BizPurInquirySheet> purInquirySheets = purInquirySheetService.listByIds(purInquiryIds);
        return BaseResult.ofSuccess(purInquirySheets);
    }

    public void syncPdIdAndPdCode(Map<VerifySameProduct, BizInquiryResult> newAddFiledProductMap, List<Long> saleInquiryIds) {
        if (CollUtil.isEmpty(newAddFiledProductMap) || CollUtil.isEmpty(saleInquiryIds)) {
            return;
        }

        List<BizSaleInquiryProduct> noFiledProduct = inquiryProductService.list(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                .in(BizSaleInquiryProduct::getInquiryId, saleInquiryIds).isNull(BizSaleInquiryProduct::getPdId));
        if (CollUtil.isEmpty(noFiledProduct)) {
            return;
        }

        List<BizSaleInquiryProduct> updateProductList = new ArrayList<>();
        noFiledProduct.forEach(i -> {
            VerifySameProduct key = new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel());
            if (newAddFiledProductMap.containsKey(key)) {
                BizInquiryResult inquiryResult = newAddFiledProductMap.get(key);
                i.setPdId(inquiryResult.getPdId());
                i.setPdCode(inquiryResult.getPdCode());
                updateProductList.add(i);
            }
        });

        inquiryProductService.updateBatchById(updateProductList);
    }

    /**
     * 列表-查看产品信息按钮
     *
     * @param id 销售询价单ID
     * @return 询价单产品列表
     */
    public BaseResult<Page<BizSaleInquiryProduct>> viewInquiryProductInfo(Long id, PageVO pageVO) {
        Page<BizSaleInquiryProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<BizSaleInquiryProduct> iPage = inquiryProductService.viewInquiryProductInfo(id, SecurityUtil.getUser().getOrgId(), page);
        List<BizSaleInquiryProduct> records = iPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(iPage);
        }

        List<Long> tempFileObjIds = records.stream().map(BizSaleInquiryProduct::getTempFileObjId)
                .filter(Objects::nonNull).distinct().toList();
        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        Map<Long, BizFileResp> fileRespMap = bizFileResps.stream().collect(Collectors.toMap(BizFileResp::getObjId,
                Function.identity(), (v1, v2) -> v1));

        // 获取产品缩略图
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(records.stream()
                .map(BizSaleInquiryProduct::getPdId).filter(Objects::nonNull).toList());
        records.forEach(i -> {
            if (Objects.nonNull(i.getTempFileObjId()) && fileRespMap.containsKey(i.getTempFileObjId())) {
                i.setPdMainPath(fileRespMap.get(i.getTempFileObjId()).getFilePath());
            }
            if (Objects.nonNull(i.getPdId()) && longStringMap.containsKey(i.getPdId())) {
                i.setPdMainPath(longStringMap.get(i.getPdId()));
            }
        });
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<Page<BizInquiryResult>> viewHistoryQuotation(Long id, Long resultId, Long supplierId, PageVO pageVO) {
        Page<BizInquiryResult> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<BizInquiryResult> iPage = bizInquiryResultService.viewHistoryQuotation(id, resultId, supplierId, page);
        return BaseResult.ofSuccess(iPage);
    }

    public List<Integer> querySheetStatusByIds(List<Long> saleInquiryIds) {
        return baseMapper.querySheetStatusByIds(saleInquiryIds);
    }

    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALES_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.UPDATE, ids = "#inquiryId")
    public void quotationInsertChangeInquiryCompleted(Long inquiryId) {
        // 修改询价单状态为已完成
        update(new LambdaUpdateWrapper<BizSaleInquirySheet>()
                .set(BizSaleInquirySheet::getSheetStatus, BizInquiryStatusEnum.COMPLETED.getValue())
                .eq(BizSaleInquirySheet::getInquiryId, inquiryId));

        // 单据状态变更为已完成时，采购询价单对应的销售询价单都已完成时，同步采购询价单的状态为已完成
        selfService.sheetCompletedBusinessProcess(inquiryId);
    }
}
