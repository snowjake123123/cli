package com.huake.erp.business.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizPurInquiryReceiveRelateMapper;
import com.huake.erp.business.dao.BizPurInquirySheetMapper;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizChatMember;
import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquiryReceiveRelate;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.BizChatGroupService;
import com.huake.erp.business.service.BizChatMemberService;
import com.huake.erp.business.service.BizChatMessageService;
import com.huake.erp.business.service.BizInquiryResultService;
import com.huake.erp.business.service.BizSaleInquiryProductService;
import com.huake.erp.business.service.BizSaleInquirySheetService;
import com.huake.erp.business.vo.req.BizPurQuotationCoordinatorReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryLadderPriceReqVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryLadderPriceVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryQuotedReqVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquirySheetReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurInquirySheetVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetAuthorityRespVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetReceiveRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetPageVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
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
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DoubleLongVO;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.PdSupplierPriceReqVo;
import com.huake.erp.product.vo.req.ProductUpsertSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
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
 * 采购询价单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.CHAT_MESSAGE_FILE})
@Slf4j
public class BizPurInquirySheetService extends ServiceImpl<BizPurInquirySheetMapper, BizPurInquirySheet> implements IFileObjService {

    @Resource
    private BizChatGroupService chatGroupService;
    @Resource
    private BizPurInquirySheetService selfService;
    @Resource
    private BizPurInquirySheetMapper purInquirySheetMapper;
    @Resource
    private BizPurInquiryReceiveRelateMapper receiveRelateMapper;
    @Resource
    private BizPurInquiryProductService inquiryProductService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizInquiryResultService bizInquiryResultService;
    @Resource
    private BizPurInquirySkuLadderPriceService purInquirySkuLadderPriceService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizChatMemberService chatMemberService;
    @Resource
    private BizSaleInquirySheetService saleInquirySheetService;
    @Resource
    private BizChatMessageService bizChatMessageService;
    @Resource
    private PdInfoSpuService pdInfoService;
    @Resource
    private BizSaleInquiryProductService saleInquiryProductService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;

    /**
     * 新增采购询价单
     *
     * @param inquirySheetVo 采购询价单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> save(BizPurInquirySheetVo inquirySheetVo, Integer quotedStatus) {
        // 判断接收人不能为当前询价人
        List<Long> receivedByList = inquirySheetVo.getAddReceivedList();
        if (CollUtil.isNotEmpty(receivedByList)
                && Objects.nonNull(inquirySheetVo.getPreparedBy())
                && inquirySheetVo.getAddReceivedList().contains(inquirySheetVo.getPreparedBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INQUIRER_CANNOT_NOT_RECIPIENT);
        }

        List<BizPurInquiryProductSpu> productSpuList = inquirySheetVo.getProductSpuList();
        if (CollUtil.isNotEmpty(productSpuList)) {
            // 校验产品唯一性，根据 产品名称、产品型号、产品规格进行唯一性校验
            Map<VerifySameProduct, List<BizPurInquiryProductSpu>> collect = productSpuList.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getPdCnName())
                            || CharSequenceUtil.isNotBlank(i.getPdCnModel())
                            || CharSequenceUtil.isNotBlank(i.getSpecsCnName()))
                    .collect(Collectors.groupingBy(i -> new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel())));
            collect.forEach((k, v) -> {
                if (CollUtil.isNotEmpty(v) && v.size() > 1) {
                    Set<Long> saleInquiryIds = v.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).collect(Collectors.toSet());
                    if (saleInquiryIds.size() != v.size()) {
                        throw new ServiceException(BusinessCenterErrorCode.E39434);
                    }
                }
            });
        }

        SecurityUserInfo userInfo = SecurityUtil.getUser().getOriginalUser();
        // 按「中文名+英文名」复合键解析计量单位，兜底回填英文名与符号（表无对应列，仅随对象流转供后续链路使用）
        sysMeteringUnitService.enrichMeterUnit(productSpuList,
                BizPurInquiryProductSpu::getMeterUnitName, BizPurInquiryProductSpu::getMeterUnitEnName,
                BizPurInquiryProductSpu::setMeterUnitEnName, BizPurInquiryProductSpu::setMeterUnitSymbol);
        // 持久化询价单数据
        BizPurInquirySheet purInquirySheet = new BizPurInquirySheet();
        BeanUtils.copyProperties(inquirySheetVo, purInquirySheet);
        purInquirySheet.setOrgId(userInfo.getOrgId());
        purInquirySheet.setCreateBy(userInfo.getUserId());
        purInquirySheet.setCreateName(userInfo.getRealName());
        purInquirySheet.setInquiryId(IdWorker.getId());

        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_INQUIRY_SHEET,
                BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET, purInquirySheet.getInquiryId(),
                purInquirySheet.getSheetCode(), userInfo.getOrgId(), userInfo.getTenantId());
        purInquirySheet.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        if (Objects.nonNull(quotedStatus)) {
            purInquirySheet.setQuotationStatus(quotedStatus);
        }
        baseMapper.insert(purInquirySheet);
        // 持久化询价单产品信息
        if (CollUtil.isNotEmpty(productSpuList)) {
            inquiryProductService.insertInquiryProductBatch(purInquirySheet, productSpuList, true);
            // 获取所有产品对应的销售询价单ID
            List<Long> saleInquiryIds = productSpuList.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).filter(Objects::nonNull).distinct().toList();
            if (CollUtil.isNotEmpty(saleInquiryIds)) {
                // 添加采购询价单询价人到销售询价单接收人中
                saleInquirySheetService.insertReceiveRelateBatch(saleInquiryIds, null, purInquirySheet.getPreparedBy());
                // 添加采购询价单询价人到销售询价单聊天群组中
                chatGroupService.changeGroupMembers(saleInquiryIds, purInquirySheet.getPreparedBy(), null);
            }

            // 把产品信息同步到销售询价单中
            syncUnArchivedProductInfoToSaleInquiry(purInquirySheet.getSheetCode(), productSpuList);
        }
        // 持久化询价单接收人关联信息
        if (CollUtil.isNotEmpty(receivedByList)) {
            insertReceiveRelateBatch(purInquirySheet.getInquiryId(), receivedByList);
        }
        Set<Long> addGroupMembers = receivedByList.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        // 初始化聊天群组、群组成员信息
        initChatGroup(purInquirySheet, addGroupMembers);

        //插入附件信息中的orderId
        sysFileService.updateFileRelated(inquirySheetVo.getFileReq(), purInquirySheet.getInquiryId());
        return BaseResult.ofSuccess(purInquirySheet.getInquiryId());
    }

    private void syncUnArchivedProductInfoToSaleInquiry(String code, List<BizPurInquiryProductSpu> productSpuList) {
        // 过滤出生成的询价产品
        List<BizPurInquiryProductSpu> generateInquiryProducts = productSpuList.stream()
                .filter(i -> Objects.nonNull(i.getSaleInquiryProductId())).toList();
        if (CollUtil.isEmpty(generateInquiryProducts)) {
            return;
        }

        Map<Long, BizPurInquiryProductSpu> purSpuMapToSaleInquiryMap = generateInquiryProducts.stream()
                .collect(Collectors.toMap(BizPurInquiryProductSpu::getSaleInquiryProductId, Function.identity(), (k1, k2) -> k1));

        // 获取对应的销售询价单产品信息
        List<Long> saleInquiryProductIds = generateInquiryProducts.stream().map(BizPurInquiryProductSpu::getSaleInquiryProductId).toList();
        List<BizSaleInquiryProduct> saleInquiryProducts = saleInquiryProductService.listByIds(saleInquiryProductIds);
        saleInquiryProducts.forEach(i -> {
            if (purSpuMapToSaleInquiryMap.containsKey(i.getId())) {
                BizPurInquiryProductSpu spu = purSpuMapToSaleInquiryMap.get(i.getId());
                i.setPurInquiryId(spu.getInquiryId());
                i.setPurInquiryCode(code);
                i.setPurInquiryProductSpuId(spu.getId());
                i.setIsGeneratePurInquiry(Boolean.TRUE);
                i.setPdId(spu.getPdId());
                i.setPdCode(spu.getPdCode());
                i.setPdCnName(spu.getPdCnName());
                i.setPdCnModel(spu.getPdCnModel());
                i.setSpecsCnName(spu.getSpecsCnName());
                i.setMeterUnitName(spu.getMeterUnitName());
            }
        });

        if (CollUtil.isNotEmpty(saleInquiryProducts)) {
            saleInquiryProductService.updateBatchById(saleInquiryProducts);
        }

    }

    /**
     * 手动新增的采购询价单同步阶梯报价至产品档案
     *
     * @param ladderPriceList 采购询价单id
     */
    private void newAddSyncLadderPriceToPdArchive(List<BizPurInquirySkuLadderPrice> ladderPriceList) {
        if (CollUtil.isEmpty(ladderPriceList)) {
            return;
        }

        Map<Long, List<BizPurInquirySkuLadderPrice>> skuLadderPriceMap = ladderPriceList.stream()
                .collect(Collectors.groupingBy(BizPurInquirySkuLadderPrice::getSkuPdId));

        skuLadderPriceMap.forEach((k, v) -> {
            if (v.size() > 3) {
                log.error("newAddSyncLadderPriceToPdArchive >>> 产品ID为{}的阶梯报价数量不能超过3个", k);
                throw new ServiceException(BusinessCenterErrorCode.E39466);
            }
            PdSupplierPriceReqVo priceReqVo = new PdSupplierPriceReqVo();
            priceReqVo.setSkuPdId(k);
            List<PdPriceSku> priceList = new ArrayList<>();
            v.forEach(i -> {
                PdPriceSku priceSku = new PdPriceSku();
                BeanUtils.copyProperties(i, priceSku);
                priceList.add(priceSku);
            });
            priceReqVo.setPriceList(priceList);
            pdInfoSkuService.saveSkuPrice(priceReqVo);
        });
    }


    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> savePurchaseInquirySheet(BizPurInquirySheet saleInquirySheet) {
        baseMapper.insert(saleInquirySheet);
        return BaseResult.ofSuccess(saleInquirySheet.getInquiryId());
    }

    /**
     * 初始化采购询价单聊天群组信息
     *
     * @param saleInquirySheet 询价单信息
     */
    private void initChatGroup(BizPurInquirySheet saleInquirySheet, Set<Long> groupMembers) {
        BizChatGroup chatGroup = new BizChatGroup();
        chatGroup.setBillId(saleInquirySheet.getInquiryId());
        chatGroup.setBillType(BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET.getValue());
        chatGroup.setCustomerId(CommonConstants.ZERO_LONG);
        if (Objects.nonNull(saleInquirySheet.getCooperationBy()) && !saleInquirySheet.getCooperationBy().equals(NumberConstants.LONG_ZERO)) {
            groupMembers.add(saleInquirySheet.getCooperationBy());
        }
        if (Objects.nonNull(saleInquirySheet.getPreparedBy())) {
            groupMembers.add(saleInquirySheet.getPreparedBy());
        }
        BaseResult<BizChatGroup> chatGroupBaseResult = chatGroupService.init(chatGroup, groupMembers);
        if (chatGroupBaseResult.isSuccess()) {
            BizChatGroup bizChatGroup = chatGroupBaseResult.getData();
            saleInquirySheet.setChatGroupId(bizChatGroup.getGroupId());
        }
    }


    /**
     * 删除采购询价单
     *
     * @param ids 采购询价单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurInquirySheet.class, ids = "#ids")
    public BaseResult<String> delete(List<Long> ids) {
        // 校验参数
        if (ObjectUtil.isEmpty(ids)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 判断是否存在非咨询中状态的单据
        LambdaQueryWrapper<BizPurInquirySheet> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BizPurInquirySheet::getInquiryId, ids);
        List<BizPurInquirySheet> bizPurInquirySheets = baseMapper.selectList(queryWrapper);
        long count = bizPurInquirySheets.stream()
                .filter(v -> !BizInquiryStatusEnum.UN_COMPLETED.getValue().equals(v.getSheetStatus())).count();
        if (count > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }
        // 判断如果对应的销售询价单是已完成状态，则不允许删除
        List<BizPurInquiryProductSpu> purInquiryProductSpus = inquiryProductService.listByPurInquiryIds(ids);
        if (CollUtil.isNotEmpty(purInquiryProductSpus)) {
            List<Long> saleInquiryIds = purInquiryProductSpus.stream().map(BizPurInquiryProductSpu::getSaleInquiryId)
                    .filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(saleInquiryIds)) {
                // 查询所有销售询价单状态
                List<Integer> saleInquiryStatuses = saleInquirySheetService.querySheetStatusByIds(saleInquiryIds);
                if (saleInquiryStatuses.contains(BizInquiryStatusEnum.COMPLETED.getValue())) {
                    return BaseResult.ofFail(BusinessCenterErrorCode.CORRESPONDING_SALES_INQUIRY_FORM_HAS_BEEN_COMPLETED);
                }

                List<Long> tempFileObjIds = purInquiryProductSpus.stream().map(BizPurInquiryProductSpu::getTempFileObjId).toList();
                sysFileService.deleteFileByObjIds(tempFileObjIds);

                // 删除之后将对应销售询价单的产品生成采购状态更新为未生成
                List<Long> saleInquiryProductIds = purInquiryProductSpus.stream().map(BizPurInquiryProductSpu::getSaleInquiryProductId)
                        .filter(Objects::nonNull).toList();
                saleInquiryProductService.updateIsGenerateStatus(saleInquiryIds, saleInquiryProductIds);
            }
        }

        // 逻辑删除
        baseMapper.deleteByIds(ids);

        // 删除对应的询价产品和询价产品单价
        inquiryProductService.deleteBySheetIds(ids);

        // 删除询价单的附件和聊天附件
        sysFileService.deleteFileByObjIds(ids);

        // 删除询价结果中的sku报价信息
        bizInquiryResultService.deleteByPurInquiryIds(ids);

        // 删除阶梯报价信息
        purInquirySkuLadderPriceService.remove(new LambdaQueryWrapper<BizPurInquirySkuLadderPrice>()
                .in(BizPurInquirySkuLadderPrice::getPurInquiryId, ids));

        return BaseResult.ofSuccess();
    }

    /**
     * 修改采购询价单
     *
     * @param id             采购询价单id
     * @param inquirySheetVo 修改参数实体类
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizPurInquirySheet.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.UPDATE, ids = "#id")
    public BaseResult<Long> edit(Long id, BizPurInquirySheetVo inquirySheetVo, Integer quotedStatus) {
        List<Long> receivedByList = inquirySheetVo.getAddReceivedList();
        if (CollUtil.isNotEmpty(receivedByList)
                && Objects.nonNull(inquirySheetVo.getPreparedBy())
                && inquirySheetVo.getAddReceivedList().contains(inquirySheetVo.getPreparedBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INQUIRER_CANNOT_NOT_RECIPIENT);
        }
        // 校验
        BizPurInquirySheet purInquirySheet = getBizPurInquirySheetById(id);
        List<BizPurInquiryProductSpu> productSpuList = inquirySheetVo.getProductSpuList();
        if (CollUtil.isNotEmpty(productSpuList)) {
            // 校验产品唯一性，根据 产品名称、产品型号、产品规格进行唯一性校验
            Map<VerifySameProduct, List<BizPurInquiryProductSpu>> collect = productSpuList.stream()
                    .filter(i -> CharSequenceUtil.isNotBlank(i.getPdCnName())
                            || CharSequenceUtil.isNotBlank(i.getPdCnModel())
                            || CharSequenceUtil.isNotBlank(i.getSpecsCnName()))
                    .collect(Collectors.groupingBy(i -> new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel())));
            collect.forEach((k, v) -> {
                if (CollUtil.isNotEmpty(v) && v.size() > 1) {
                    Set<Long> saleInquiryIds = v.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).collect(Collectors.toSet());
                    if (saleInquiryIds.size() != v.size()) {
                        throw new ServiceException(BusinessCenterErrorCode.E39434);
                    }
                }
            });
        }

        Long oldPrepared = purInquirySheet.getPreparedBy();
        Long newPrepared = inquirySheetVo.getPreparedBy();
        // 删除相关联数据
        List<Long> delReceivedList = inquirySheetVo.getDelReceivedList();
        if (CollUtil.isNotEmpty(delReceivedList)) {
            if (CollUtil.isNotEmpty(inquirySheetVo.getAddReceivedList())) {
                delReceivedList.addAll(inquirySheetVo.getAddReceivedList());
            }
            receiveRelateMapper.deleteByUserId(id, delReceivedList);
        } else {
            delReceivedList = new ArrayList<>();
        }
        Set<Long> delGroupMembers = new HashSet<>(delReceivedList);
        if (Objects.nonNull(purInquirySheet.getPreparedBy())) {
            delGroupMembers.add(purInquirySheet.getPreparedBy());
        }
        if (Objects.nonNull(purInquirySheet.getCooperationBy())) {
            delGroupMembers.add(purInquirySheet.getCooperationBy());
        }

        // 更新询价单数据 询价人为空则置为空
        BeanUtil.copyProperties(inquirySheetVo, purInquirySheet);
        if (purInquirySheet.getCooperationBy() == null) {
            purInquirySheet.setCooperationBy(0L);
        }

        baseMapper.updateById(purInquirySheet);

        if (CollUtil.isNotEmpty(inquirySheetVo.getDeletePurInquiryProductSkuIds())) {
            // 查询对应的询价sku信息产品
            List<BizPurInquiryProductSku> bizPurInquiryProductSkus = inquiryProductService.selectInquiryProductSkuInfo(inquirySheetVo.getDeletePurInquiryProductSkuIds());
            List<Long> deleteSkuPdIds = bizPurInquiryProductSkus.stream().map(BizPurInquiryProductSku::getSkuPdId).filter(Objects::nonNull).distinct().toList();
            if (CollUtil.isNotEmpty(deleteSkuPdIds)) {
                purInquirySkuLadderPriceService.deleteOldLadderPrice(id, deleteSkuPdIds);
            }
            List<Long> deleteSkuIds = inquirySheetVo.getDeletePurInquiryProductSkuIds();
            inquiryProductService.deleteInquiryProductSkuBatch(deleteSkuIds);
        }
        List<BizPurInquiryProductSku> skuPdList = new ArrayList<>();
        if (CollUtil.isNotEmpty(productSpuList)) {
            // 按「中文名+英文名」复合键解析计量单位，兜底回填英文名与符号（表无对应列，仅随对象流转供后续链路使用）
            sysMeteringUnitService.enrichMeterUnit(productSpuList,
                    BizPurInquiryProductSpu::getMeterUnitName, BizPurInquiryProductSpu::getMeterUnitEnName,
                    BizPurInquiryProductSpu::setMeterUnitEnName, BizPurInquiryProductSpu::setMeterUnitSymbol);
            // 更新询价产品信息(删除关联信息)
            inquiryProductService.deleteBySpuIds(inquirySheetVo.getDeletePurInquiryProductIds(), inquirySheetVo.getDeletePurInquiryProductSkuIds());
            // 更新询价产品信息(更新关联信息)
            skuPdList = inquiryProductService.insertInquiryProductBatch(purInquirySheet, productSpuList, false);
            // 获取所有产品对应的销售询价单ID
            List<Long> saleInquiryIds = productSpuList.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).filter(Objects::nonNull).distinct().toList();
            if (CollUtil.isNotEmpty(saleInquiryIds)) {
                // 添加采购询价单询价人到销售询价单接收人中
                saleInquirySheetService.insertReceiveRelateBatch(saleInquiryIds, oldPrepared, newPrepared);
                // 添加采购询价单询价人到销售询价单聊天群组中
                chatGroupService.changeGroupMembers(saleInquiryIds, newPrepared, oldPrepared);
            }

            // 把未建档产品信息同步更新到销售询价单中
            syncUnArchivedProductInfoToSaleInquiry(purInquirySheet.getSheetCode(), productSpuList);
        }

        // 更新接收人关联数据
        insertReceiveRelateBatch(id, inquirySheetVo.getAddReceivedList());

        // 从销售询价单生成的需要初始化聊天群组、群组成员信息
        List<Long> addReceivedList = inquirySheetVo.getAddReceivedList();
        BizChatGroup chatGroup = chatGroupService.selectChatGroupByBillId(id);
        Set<Long> addGroupMembers = addReceivedList.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (Objects.nonNull(inquirySheetVo.getPreparedBy())) {
            addGroupMembers.add(inquirySheetVo.getPreparedBy());
        }
        if (Objects.nonNull(inquirySheetVo.getCooperationBy())) {
            addGroupMembers.add(inquirySheetVo.getCooperationBy());
        }
        if (Objects.isNull(chatGroup)) {
            initChatGroup(purInquirySheet, addGroupMembers);
        }

        chatGroupService.changeGroupMembers(purInquirySheet.getInquiryId(), addGroupMembers,
                delGroupMembers);
        // 新增单据已完成同步阶梯报价信息
        newAddSyncSkuLadderPrice(id, inquirySheetVo, skuPdList);
        //修改采购询价单附件信息
        sysFileService.updateFileRelated(inquirySheetVo.getFileReq(), id);

        return BaseResult.ofSuccess(id);
    }

    private void syncProductFilingInfo(Long id, List<BizPurInquiryProductSpu> productSpuList) {
        List<BizInquiryResult> noFileInquiryResults = bizInquiryResultService.queryNoFileInquiryResultByPurInquiryId(id);

        if (CollUtil.isNotEmpty(noFileInquiryResults)) {
            Map<VerifySameProduct, List<BizInquiryResult>> noFiledInquiryResultMap = noFileInquiryResults.stream()
                    .collect(Collectors.groupingBy(i -> new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel())));

            Map<VerifySameProduct, BizInquiryResult> newAddFiledProductMap = new HashMap<>();
            List<BizInquiryResult> syncFiled = new ArrayList<>();
            List<Long> syncSaleInquiryIds = new ArrayList<>();
            productSpuList.forEach(i -> {
                VerifySameProduct key = new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel());
                if (noFiledInquiryResultMap.containsKey(key) && Objects.nonNull(i.getPdId())) {
                    List<BizInquiryResult> inquiryResults = noFiledInquiryResultMap.get(key);
                    inquiryResults.forEach(j -> {
                        j.setPdId(i.getPdId());
                        j.setPdCode(i.getPdCode());
                        syncFiled.add(j);
                    });
                    newAddFiledProductMap.put(key, inquiryResults.get(0));
                    syncSaleInquiryIds.add(i.getSaleInquiryId());
                }
            });
            if (CollUtil.isNotEmpty(syncFiled)) {
                bizInquiryResultService.updateBatchById(syncFiled);
            }
            if (CollUtil.isNotEmpty(newAddFiledProductMap)) {
                saleInquirySheetService.syncPdIdAndPdCode(newAddFiledProductMap, syncSaleInquiryIds);
            }
        }
    }

    private void newAddSyncSkuLadderPrice(Long id, BizPurInquirySheetVo inquirySheetVo, List<BizPurInquiryProductSku> skuPdList) {
        if (NumberConstants.INTEGER_ZERO.equals(inquirySheetVo.getSource())
                && BizOrderStatusEnum.COMPLETED.getValue().equals(inquirySheetVo.getSheetStatus())
                && CollUtil.isNotEmpty(skuPdList)) {
            List<Long> syncSkuPdIds = skuPdList.stream().filter(i -> Boolean.TRUE.equals(i.getIsSync()))
                    .map(BizPurInquiryProductSku::getSkuPdId).toList();
            if (CollUtil.isNotEmpty(syncSkuPdIds)) {
                List<BizPurInquirySkuLadderPrice> skuLadderPriceList = purInquirySkuLadderPriceService.list(new LambdaQueryWrapper<BizPurInquirySkuLadderPrice>()
                        .eq(BizPurInquirySkuLadderPrice::getPurInquiryId, id)
                        .in(BizPurInquirySkuLadderPrice::getSkuPdId, syncSkuPdIds));
                newAddSyncLadderPriceToPdArchive(skuLadderPriceList);
            }
        }
    }

    private void updateSpuInquiryResult(Long id, List<BizPurInquiryProductSpu> productSpuList, BizPurInquirySheet purInquirySheet) {
//        Map<VerifySameProduct, List<BizPurInquiryProductSpu>> spuProductMap = productSpuList.stream()
//                .collect(Collectors.groupingBy(i ->
//                        new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel())));
        // 同步修改询价结果表中spu信息
        // 获取对应询价结果表中spu产品信息
        List<BizInquiryResult> spuInquiryResults = bizInquiryResultService.querySpuInquiryResultByPurInquiryId(id);
        spuInquiryResults.forEach(i -> {
            i.setPurPreparedBy(purInquirySheet.getPreparedBy());
//            VerifySameProduct key = new VerifySameProduct(i.getPdCnName(), i.getSpecsCnName(), i.getPdCnModel());
//            if (spuProductMap.containsKey(key)) {
//                List<BizPurInquiryProductSpu> bizPurInquiryProductSpus = spuProductMap.get(key);
//                bizPurInquiryProductSpus.forEach(j -> {
//                    if (j.getSaleInquiryId().equals(i.getSaleInquiryId())) {
//                        i.setPurInquiryProductSpuId(j.getId());
//                    }
//                });
//            }
        });
        bizInquiryResultService.updateBatchById(spuInquiryResults);
    }


    /**
     * 根据id获取采购询价单信息
     *
     * @param id 采购询价单id
     * @return 采购询价单信息
     */
    public BizPurInquirySheet getBizPurInquirySheetById(Long id) {
        BizPurInquirySheet purInquirySheet = baseMapper.selectById(id);
        if (ObjectUtil.isNull(purInquirySheet) || NormalDeleteEnum.DELETED.getKey().equals(purInquirySheet.getDeleteFlag())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return purInquirySheet;
    }


    /**
     * 批量新增询价单接收人关联信息
     *
     * @param id       询价单id
     * @param receives 接收人id集合
     */
    private void insertReceiveRelateBatch(Long id, List<Long> receives) {
        if (CollUtil.isEmpty(receives)) {
            return;
        }
        List<BizPurInquiryReceiveRelate> relateList = new ArrayList<>();
        Long tenantId = SecurityUtil.getUser().getTenantId();
        for (Long userId : receives) {
            BizPurInquiryReceiveRelate relate = new BizPurInquiryReceiveRelate();
            relate.setInquiryId(id);
            relate.setUserId(userId);
            relate.setTenantId(tenantId);
            relateList.add(relate);
        }
        receiveRelateMapper.insertReceiveBatch(relateList);
    }

    /**
     * 分页查询采购询价单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 采购询价单列表
     */
    public BaseResult<Page<BizPurInquirySheetPageVo>> findList(BizPurInquirySheetReqVo sheetReqVo) {
        Page<BizPurInquirySheetPageVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setCreateBy(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        Page<BizPurInquirySheetPageVo> iPage = purInquirySheetMapper.findList(page, sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        iPage.getRecords().forEach(i -> {
            if (Objects.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 采购询价单详情信息
     */
    public BaseResult<BizPurInquirySheetRespVo> findById(Long id) {
        // 获取基本数据信息
        BizPurInquirySheetRespVo sheetRespVo = purInquirySheetMapper.findById(id, SecurityUtil.getUser().getOriginalUser().getOrgId());
        if (ObjectUtil.isNull(sheetRespVo)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.nonNull(sheetRespVo.getCooperationBy())) {
            SysUser cooperation = userQueryService.getUserById(sheetRespVo.getCooperationBy());
            if (Objects.nonNull(cooperation)) {
                sheetRespVo.setCooperationName(cooperation.getRealName());
            }
        }
        if (Objects.nonNull(sheetRespVo.getCreateBy())) {
            SysUser creator = userQueryService.getUserById(sheetRespVo.getCreateBy());
            if (Objects.nonNull(creator)) {
                sheetRespVo.setCreateName(creator.getRealName());
            }
        }

        List<BizPurInquiryProductSpu> inquiryProducts = inquiryProductService.getInquiryProductList(id);
        // 获取未建档询价产品对应的产品图片
        List<Long> tempFileObjIds = inquiryProducts.stream().map(BizPurInquiryProductSpu::getTempFileObjId).filter(Objects::nonNull).toList();
        List<BizFileResp> bizFileResps;
        if (BizSourceBillTypeEnum.NONE.getValue().equals(sheetRespVo.getSource())) {
            // 新增的采购询价单
            bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                    FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        } else {
            bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                    FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        }

        Map<Long, BizFileResp> fileRespMap = bizFileResps.stream()
                .collect(Collectors.toMap(BizFileResp::getObjId, Function.identity(), (v1, v2) -> v1));
        // 获取产品缩略图
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(inquiryProducts.stream()
                .map(BizPurInquiryProductSpu::getPdId).filter(Objects::nonNull).toList());
        inquiryProducts.forEach(i -> {
            if (Objects.nonNull(i.getTempFileObjId()) && fileRespMap.containsKey(i.getTempFileObjId())) {
                BizFileResp bizFileResp = fileRespMap.get(i.getTempFileObjId());
                i.setFileResp(bizFileResp);
                BizFileReq fileReq = new BizFileReq();
                fileReq.setObjId(bizFileResp.getObjId());
                fileReq.setObjType(Integer.valueOf(bizFileResp.getObjType().toString()));
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(bizFileResp, sysFileRelated);
                fileReq.getAddFileList().add(sysFileRelated);
                i.setFileReq(fileReq);
            }
            i.setFilePath(longStringMap.get(i.getPdId()));
        });
        sheetRespVo.setInquiryProductList(inquiryProducts);

        BizChatGroup chatGroup = chatGroupService.selectChatGroupByBillId(id);
        if (Objects.nonNull(chatGroup)) {
            sheetRespVo.setChatGroupId(chatGroup.getGroupId());
        }
        //查询附件信息
        sheetRespVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.PURCHASE_INQUIRY_ORDER.getObjType()));
        return BaseResult.ofSuccess(sheetRespVo);
    }


    /**
     * 询价人列表
     */
    public BaseResult<List<SysUser>> enquirers() {
        return BaseResult.ofSuccess(baseMapper.enquirers(new PermissionParamVo(), SecurityUtil.getUser().getOrgId()));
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
        List<BizPurInquirySheet> manages = this.list(new LambdaQueryWrapper<BizPurInquirySheet>()
                .in(BizPurInquirySheet::getInquiryId, ids));
        for (BizPurInquirySheet info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSheetCode());
            model.setObjId(info.getInquiryId());
            codes.add(model);
        }
        return codes;
    }

    public BaseResult<BizSaleInquirySheetAuthorityRespVo> currentPersonEditAuthority(Long id) {
        BizPurInquirySheetRespVo sheetRespVo = purInquirySheetMapper.findById(id, SecurityUtil.getUser().getOriginalUser().getOrgId());
        if (ObjectUtil.isNull(sheetRespVo)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizSaleInquirySheetAuthorityRespVo respVo = new BizSaleInquirySheetAuthorityRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> leaderIds = userQueryService.selectUserLeader(sheetRespVo.getPreparedBy(), user.getOrgId());
        if (leaderIds.contains(user.getUserId()) || user.isOrgGeneralManager()) {
            respVo.setInquiryAuthority(Boolean.TRUE);
        }
        Set<Long> createleaderIds = userQueryService.selectUserLeader(sheetRespVo.getCreateBy(), user.getOrgId());
        if (createleaderIds.contains(user.getUserId()) || user.isOrgGeneralManager()) {
            respVo.setInquiryAuthority(Boolean.TRUE);
        }
        Set<Long> cleaderIds = userQueryService.selectUserLeader(sheetRespVo.getCooperationBy(), user.getOrgId());
        if (cleaderIds.contains(user.getUserId()) || user.isOrgGeneralManager()) {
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


    /**
     * 查询采购询价单关联的采购询价单
     *
     * @param sourceOrderId 采购询价单id
     */
    public List<BizPurInquirySheet> getPurInquirySheetBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<BizPurInquirySheet> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizPurInquirySheet::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectList(queryWrapper);
    }

    /**
     * 查询采购询价单关联的采购询价单
     *
     * @param purInquiryIds 采购询价单ID集合
     */
    public List<BizPurInquirySheet> getPurInquirySheetByIds(Set<Long> purInquiryIds) {
        return baseMapper.selectByIds(purInquiryIds);
    }


    /**
     * 采购询价单咨询状态改为已结束时，采购询价单生成的所有采购询价单咨询状态也跟随变成已结束
     *
     * @param pruInquiryIds 采购询价单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseInquirySheetStatus(Set<Long> pruInquiryIds) {
        if (CollUtil.isEmpty(pruInquiryIds)) {
            return;
        }
        List<BizPurInquirySheet> bizPurInquirySheets = getPurInquirySheetByIds(pruInquiryIds);
        if (CollUtil.isEmpty(bizPurInquirySheets)) {
            return;
        }
        bizPurInquirySheets = bizPurInquirySheets.stream()
                .filter(i -> !Objects.equals(i.getSheetStatus(), BizInquiryStatusEnum.COMPLETED.getValue()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(bizPurInquirySheets)) {
            return;
        }
        List<Long> inquiryIds = bizPurInquirySheets.stream().map(BizPurInquirySheet::getInquiryId).toList();
        update(new LambdaUpdateWrapper<BizPurInquirySheet>()
                .set(BizPurInquirySheet::getSheetStatus, BizInquiryStatusEnum.COMPLETED.getValue())
                .in(BizPurInquirySheet::getInquiryId, inquiryIds));
    }


    /**
     * 生成采购询价单
     *
     * @param saleInquirySheet 采购询价单
     */
    @Transactional(rollbackFor = Exception.class)
    public void generationPurchaseInquiry(BizSaleInquirySheet saleInquirySheet, List<BizSaleInquiryProduct> saleInquiryProducts) {
        try {
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            BizPurInquirySheet purInquirySheet = new BizPurInquirySheet();
            purInquirySheet.setInquiryId(IdWorker.getId());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_INQUIRY_SHEET, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET,
                    saleInquirySheet.getInquiryId(), "", user.getOrgId(), user.getTenantId());
            purInquirySheet.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
            purInquirySheet.setPreparedBy(user.getUserId());
            purInquirySheet.setPreparedName(user.getRealName());
            purInquirySheet.setSheetTime(new Date());
            purInquirySheet.setSheetStatus(BizInquiryStatusEnum.UN_COMPLETED.getValue());
            purInquirySheet.setReceiveName(null);
            purInquirySheet.setNeedDescription("");
            purInquirySheet.setOrgId(saleInquirySheet.getOrgId());
            purInquirySheet.setCreateName(user.getRealName());
            purInquirySheet.setChatGroupId(null);
            selfService.savePurchaseInquirySheet(purInquirySheet);

            // 持久化询价单产品信息
            List<BizPurInquiryProductSpu> inquiryProductSpuList = BeanUtil.copyToList(saleInquiryProducts, BizPurInquiryProductSpu.class);
            inquiryProductService.insertInquiryProductBatch(purInquirySheet, inquiryProductSpuList, false);
        } catch (ServiceException e) {
            log.error("generationPurchaseInquiry saleInquirySheet = {}", JSONUtil.toJsonStr(saleInquirySheet), e);
            throw e;
        } catch (Exception e) {
            log.error("generationPurchaseInquiry saleInquirySheet = {}", JSONUtil.toJsonStr(saleInquirySheet), e);
            throw new ServiceException(BusinessCenterErrorCode.E39467);
        }
    }


    /**
     * 查询采购询价单产品信息
     *
     * @param id 采购询价单id
     * @return 采购询价单产品信息
     */
    public List<BizPurInquiryProductSpu> getPdList(Long id) {
        return inquiryProductService.getInquiryProductList(id);
    }


    public BaseResult<List<DownListVo>> funnelCreator(BizPurInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PermissionParamVo permissionParamVo = new PermissionParamVo();
        permissionParamVo.setUserId(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> data = baseMapper.funnelCreator(sheetReqVo, permissionParamVo, user.getOrgId());
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (Objects.equals(i.getId(), CommonConstants.SYSTEM_BY)) {
                i.setValue(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public List<DownListVo> funnelCooperation(BizPurInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PermissionParamVo permissionParamVo = new PermissionParamVo();
        permissionParamVo.setUserId(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        List<DownListVo> funnelCooperation = baseMapper.funnelCooperation(sheetReqVo, permissionParamVo, user.getOrgId());
        Locale locale = UserLocaleContextHolder.getLocale();
        funnelCooperation.forEach(i -> {
            if (NumberConstants.LONG_ZERO.equals(i.getId())) {
                i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return funnelCooperation;
    }

    public List<DownListVo> funnelEnquirers(BizPurInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PermissionParamVo permissionParamVo = new PermissionParamVo();
        permissionParamVo.setUserId(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        return baseMapper.funnelEnquirers(sheetReqVo, permissionParamVo, user.getOrgId());
    }

    public BaseResult<Object> updateBatchCoordinator(BizPurQuotationCoordinatorReqVo reqVo) {
        List<Long> purInquiryIds = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            purInquiryIds.addAll(reqVo.getOrderIds());
        } else {
            BizPurInquirySheetReqVo quotationSheetReqVo = reqVo.getReqVo();
            Page<BizPurInquirySheetPageVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            SecurityUserInfo user = SecurityUtil.getUser();
            quotationSheetReqVo.setOrgId(user.getOrgId());
            quotationSheetReqVo.setUserId(user.getUserId());
            if (ObjectUtil.isNotNull(quotationSheetReqVo.getEndTime())) {
                quotationSheetReqVo.setEndTime(DateUtil.endOfDay(quotationSheetReqVo.getEndTime()));
            }
            Page<BizPurInquirySheetPageVo> saleInquirySheets = baseMapper.findList(page, quotationSheetReqVo);
            List<Long> orderIds = saleInquirySheets.getRecords().stream().map(BizPurInquirySheetPageVo::getInquiryId).toList();
            purInquiryIds.addAll(orderIds);
        }
        if (CollUtil.isEmpty(purInquiryIds)) {
            return BaseResult.ofSuccess();
        }

        List<BizPurInquirySheet> purInquirySheets = listByIds(purInquiryIds);
        // 查询需要更改协作人询价单的所有聊天群组
        List<BizChatGroup> chatGroups = chatGroupService.list(new LambdaQueryWrapper<BizChatGroup>()
                .in(BizChatGroup::getBillId, purInquiryIds));
        // 构建Map key:询价单id value:群组id
        Map<Long, Long> chatGroupMap = chatGroups.stream().collect(Collectors.toMap(BizChatGroup::getBillId, BizChatGroup::getGroupId));

        // 给每个询价单设置聊天群组ID
        purInquirySheets.forEach(i -> {
            if (chatGroupMap.containsKey(i.getInquiryId())) {
                i.setChatGroupId(chatGroupMap.get(i.getInquiryId()));
            }
        });
        // 查询聊天群组所有成员
        List<Long> groupIds = chatGroups.stream().map(BizChatGroup::getGroupId).toList();
        List<BizChatMember> chatMembers = chatMemberService.list(new LambdaQueryWrapper<BizChatMember>().in(BizChatMember::getGroupId, groupIds));
        Map<Long, List<BizChatMember>> chatMembersMap = chatMembers.stream().collect(Collectors.groupingBy(BizChatMember::getGroupId));

        List<BizChatMember> changeChatMember = new ArrayList<>();
        purInquirySheets.forEach(i -> {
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

        return QuickSqlUtil.updateBatchCoordinator(baseMapper, purInquiryIds, reqVo.getCooperationBy(),
                ColumnUtil.getFieldNameToUnderlineCase(BizPurInquirySheet::getInquiryId));
    }

    /**
     * 待询价产品选单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 待询价产品选单列表
     */
    public BaseResult<Page<BizPurInquirySheetPageVo>> findSelectList(BizPurInquirySheetReqVo sheetReqVo) {
        Page<BizPurInquirySheetPageVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setCreateBy(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        Page<BizPurInquirySheetPageVo> iPage = baseMapper.findSelectList(page, sheetReqVo);
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<List<DownListVo>> selectFunnelEnquirers(BizPurInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setCreateBy(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        return BaseResult.ofSuccess(baseMapper.selectFunnelEnquirers(sheetReqVo));
    }

    public BaseResult<List<DownListVo>> selectFunnelCoordinator(BizPurInquirySheetReqVo sheetReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setCreateBy(user.getUserId());
        sheetReqVo.setUserId(user.getUserId());
        List<DownListVo> downListVos = baseMapper.selectFunnelCoordinator(sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        downListVos.forEach(downListVo -> {
            if (Objects.equals(downListVo.getId(), NumberConstants.LONG_ZERO)) {
                downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(downListVos);
    }

    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurInquirySheet.class, ids = "#id")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_INQUIRY_SHEET, operateType = BizOrderOperateTypeEnum.QUOTATION, ids = "#id")
    public BaseResult<List<BizPurInquiryProductSpu>> quotedPrice(Long id,
                                                                 BizPurInquiryQuotedReqVO reqVO) {
        BizPurInquirySheet purInquirySheet = getById(id);
        if (Objects.isNull(purInquirySheet)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        List<BizPurInquiryProductSpu> quotedProducts = reqVO.getQuotedProducts();
        List<Long> deleteSkuIds = reqVO.getDeleteSkuIds();
        if (CollUtil.isNotEmpty(deleteSkuIds)) {
            inquiryProductService.deleteInquiryProductSkuBatch(deleteSkuIds);
        }
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        // 构建询价记录对象
        List<BizInquiryResult> inquiryResults = new ArrayList<>();
        for (BizPurInquiryProductSpu spu : quotedProducts) {
            List<BizPurInquiryProductSku> pdSkuList = spu.getPdSkuList();
            if (CollUtil.isEmpty(pdSkuList)) {
                continue;
            }
            for (BizPurInquiryProductSku sku : pdSkuList) {
                BizInquiryResult inquiryResult = buildSkuInquiryResultObj(id,
                        purInquirySheet.getSheetCode(),
                        purInquirySheet.getPreparedBy(),
                        spu,
                        sku,
                        originalUser);
                inquiryResults.add(inquiryResult);
            }
            spu.setIsQuoted(Boolean.TRUE);
        }

        bizInquiryResultService.saveBatch(inquiryResults);

        inquiryProductService.insertInquiryProductBatch(purInquirySheet, quotedProducts, false);

        // 把生成的产品信息同步更新到销售询价单中
        syncUnArchivedProductInfoToSaleInquiry(purInquirySheet.getSheetCode(), quotedProducts);

        // 获取该单据所有的产品报价信息，更新单据的报价状态
        List<BizPurInquiryProductSpu> inquiryProductList = inquiryProductService.listByPurInquiryIds(Collections.singletonList(id));
        LambdaUpdateWrapper<BizPurInquirySheet> wrapper = new LambdaUpdateWrapper<>();
        if (inquiryProductList.stream().allMatch(i -> Boolean.TRUE.equals(i.getIsQuoted()))) {
            wrapper.set(BizPurInquirySheet::getQuotationStatus, BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue());
        } else if (inquiryProductList.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsQuoted()))) {
            wrapper.set(BizPurInquirySheet::getQuotationStatus, BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue());
        } else {
            wrapper.set(BizPurInquirySheet::getQuotationStatus, BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue());
        }
        update(wrapper.eq(BizPurInquirySheet::getInquiryId, id));

        // 查询需要发消息的销售询价单信息
        List<Long> saleInquiryIds = quotedProducts.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(saleInquiryIds)) {
            List<BizSaleInquirySheet> saleInquirySheets = saleInquirySheetService.listByIds(saleInquiryIds);
            Map<Long, BizSaleInquirySheet> saleInquirySheetMap = saleInquirySheets.stream()
                    .collect(Collectors.toMap(BizSaleInquirySheet::getInquiryId, Function.identity(), (k1, k2) -> k1));
            // 给报价产品对应的销售询价单接收人发送消息
            Map<Long, List<BizPurInquiryProductSpu>> pushMsgMap = quotedProducts.stream().filter(i -> Objects.nonNull(i.getSaleInquiryId()))
                    .collect(Collectors.groupingBy(BizPurInquiryProductSpu::getSaleInquiryId));
            pushMsgMap.forEach((k, v) -> {
                String productNames = v.stream().map(BizPurInquiryProductSpu::getPdCnName).filter(StringUtils::isNotBlank)
                        .distinct().collect(Collectors.joining(","));
                if (StringUtils.isNotBlank(productNames)) {
                    // 给销售询价单发送聊天消息
                    sendSaleInquiryChatMessage(k, v, originalUser, productNames, saleInquirySheetMap);
                }
            });
        }
        return BaseResult.ofSuccess(quotedProducts);
    }

    private static void pushQuotedMessage(List<BizInquiryResult> v, SecurityUserInfo originalUser, String productNames) {
        Set<Long> toIds = new HashSet<>();
        v.stream().map(BizInquiryResult::getSalePreparedBy)
                .filter(Objects::nonNull)
                .forEach(toIds::add);
        if (CollUtil.isNotEmpty(toIds)) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(toIds);
            messagePushParam.setOrgId(originalUser.getOrgId());
            messagePushParam.setTenantId(originalUser.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{productNames});
            messagePushParam.setBodyParam(bodyParam);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PUR_INQUIRY_QUOTED_REMINDER_MSG, messagePushParam);
        }
    }

    private void sendSaleInquiryChatMessage(Long k,
                                            List<BizPurInquiryProductSpu> v,
                                            SecurityUserInfo originalUser,
                                            String productNames,
                                            Map<Long, BizSaleInquirySheet> saleInquirySheetMap) {
        BizChatGroup bizChatGroup = chatGroupService.checkChatGroupByBillId(k, false);
        BizChatMessage chatMessage = new BizChatMessage();
        chatMessage.setGroupId(bizChatGroup.getGroupId());
        Set<String> contentUserNames = new HashSet<>();
        Set<String> directMember = new HashSet<>();
        v.forEach(i -> {
            if (!saleInquirySheetMap.containsKey(i.getSaleInquiryId())) {
                return;
            }
            BizSaleInquirySheet bizSaleInquirySheet = saleInquirySheetMap.get(i.getSaleInquiryId());
            if (originalUser.getUserId().equals(bizSaleInquirySheet.getPreparedBy())) {
                return;
            }
            if (CharSequenceUtil.isNotBlank(bizSaleInquirySheet.getPreparedName())) {
                contentUserNames.add("@" + bizSaleInquirySheet.getPreparedName());
            }
            if (Objects.nonNull(bizSaleInquirySheet.getPreparedBy())) {
                directMember.add(bizSaleInquirySheet.getPreparedBy().toString());
            }
        });
        if (CollUtil.isEmpty(contentUserNames)) {
            return;
        }
        String contentUserName = String.join(" ", contentUserNames);
        chatMessage.setContent(contentUserName + ", 产品 " + productNames + "，已报价");
        chatMessage.setDirectMember(String.join(",", directMember));
        bizChatMessageService.addMessage(k, chatMessage);
    }

    @NotNull
    private static BizInquiryResult buildSkuInquiryResultObj(Long id,
                                                             String code,
                                                             Long preparedBy,
                                                             BizPurInquiryProductSpu spu,
                                                             BizPurInquiryProductSku sku,
                                                             SecurityUserInfo originalUser) {
        BizInquiryResult inquiryResult = new BizInquiryResult();
        inquiryResult.setSaleInquiryId(spu.getSaleInquiryId());
        inquiryResult.setSaleInquiryCode(spu.getSaleInquiryCode());
        inquiryResult.setPurInquiryId(id);
        inquiryResult.setPurInquiryCode(code);
        inquiryResult.setPdId(spu.getPdId());
        inquiryResult.setSkuPdId(sku.getSkuPdId());
        inquiryResult.setPdCode(spu.getPdCode());
        inquiryResult.setPdCnName(spu.getPdCnName());
        inquiryResult.setPdCnModel(spu.getPdCnModel());
        inquiryResult.setSpecsCnName(spu.getSpecsCnName());
        inquiryResult.setMeterUnitName(spu.getMeterUnitName());
        inquiryResult.setSupplierId(sku.getSupplierId());
        inquiryResult.setSupplierCode(sku.getSupplierCode());
        inquiryResult.setPdNumber(spu.getPdNumber());
        inquiryResult.setPdRemark(sku.getPdRemark());
        inquiryResult.setPurPreparedBy(preparedBy);
        inquiryResult.setSaleGuidancePrice(sku.getSaleGuidancePrice());
        inquiryResult.setPurInquiryProductSpuId(spu.getId());
        inquiryResult.setPurInquiryProductSkuId(sku.getId());
        inquiryResult.setSaleInquiryProductId(spu.getSaleInquiryProductId());
        inquiryResult.setQuotationTime(new Date());
        inquiryResult.setTenantId(originalUser.getTenantId());
        return inquiryResult;
    }

    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurInquirySheet.class, ids = "#ladderPriceVO.purInquiryId")
    public BaseResult<Object> saveOrEditLadderPrice(BizPurInquiryLadderPriceVO ladderPriceVO) {
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        Long purInquiryId = ladderPriceVO.getPurInquiryId();
        Long skuPdId = ladderPriceVO.getSkuPdId();
        // 删除原阶梯报价信息
        if (ObjectUtil.isNotNull(skuPdId)) {
            purInquirySkuLadderPriceService.deleteOldLadderPrice(purInquiryId, Collections.singletonList(skuPdId));
        }

        // 新增阶梯报价信息
        List<BizPurInquirySkuLadderPrice> priceList = ladderPriceVO.getPriceList();
        priceList.forEach(i -> {
            i.setPurInquiryId(purInquiryId);
            i.setSkuPdId(skuPdId);
            i.setCreateBy(originalUser.getUserId());
            i.setCreateTime(new Date());
            i.setUpdateBy(originalUser.getUserId());
            i.setUpdateTime(new Date());
            i.setTenantId(originalUser.getTenantId());
        });
        purInquirySkuLadderPriceService.saveBatch(priceList);

        // 更新是否同步信息
        inquiryProductService.updateSyncStatus(purInquiryId, skuPdId, ladderPriceVO.getIsSync());

        return BaseResult.ofSuccess();
    }

    public BaseResult<List<BizPurInquirySkuLadderPrice>> listLadderPrice(BizPurInquiryLadderPriceReqVO reqVO) {

        List<BizPurInquirySkuLadderPrice> result = purInquirySkuLadderPriceService.list(new LambdaQueryWrapper<BizPurInquirySkuLadderPrice>()
                .eq(BizPurInquirySkuLadderPrice::getPurInquiryId, reqVO.getPurInquiryId())
                .eq(BizPurInquirySkuLadderPrice::getSkuPdId, reqVO.getSkuPdId()));

        return BaseResult.ofSuccess(result);
    }

    public void syncLadderPriceToPdArchive(Set<Long> purInquiryIds) {
        if (CollUtil.isEmpty(purInquiryIds)) {
            return;
        }
        // 根据采购询价单ID查询需要同步的sku产品信息
        List<BizPurInquiryProductSku> inquiryProductSkuList = inquiryProductService.getInquiryProductSkuList(purInquiryIds);
        if (CollUtil.isEmpty(inquiryProductSkuList)) {
            return;
        }

        List<Long> skuPdIds = inquiryProductSkuList.stream().map(BizPurInquiryProductSku::getSkuPdId).toList();
        List<BizPurInquirySkuLadderPrice> skuLadderPriceList = purInquirySkuLadderPriceService.list(new LambdaQueryWrapper<BizPurInquirySkuLadderPrice>()
                .in(BizPurInquirySkuLadderPrice::getSkuPdId, skuPdIds));

        Map<DoubleLongVO, List<BizPurInquirySkuLadderPrice>> skuLadderPriceMap = skuLadderPriceList.stream()
                .filter(s -> purInquiryIds.contains(s.getPurInquiryId()))
                .collect(Collectors.groupingBy(i -> new DoubleLongVO(i.getPurInquiryId(), i.getSkuPdId())));

        skuLadderPriceMap.forEach((k, v) -> {
            if (v.size() > 3) {
                log.error("syncLadderPriceToPdArchive >>> 采购询价单ID为{}的采购询价单产品ID为{}的阶梯报价数量不能超过3个", k.getFirstId(), k.getSecondId());
                throw new ServiceException(BusinessCenterErrorCode.E39466);
            }
            PdSupplierPriceReqVo priceReqVo = new PdSupplierPriceReqVo();
            priceReqVo.setSkuPdId(k.getSecondId());
            List<PdPriceSku> priceList = new ArrayList<>();
            v.forEach(i -> {
                PdPriceSku priceSku = new PdPriceSku();
                BeanUtils.copyProperties(i, priceSku);
                priceList.add(priceSku);
            });
            priceReqVo.setPriceList(priceList);
            pdInfoSkuService.saveSkuPrice(priceReqVo);
        });
    }

    /**
     * 根据销售询价单ID更新对应采购询价单状态
     *
     * @param id 销售询价单ID
     */
    public void updatePurInquiryStatusBySaleInquiryId(Long id) {
        List<Long> purInquiryIds = bizInquiryResultService.queryPurInquiryIdsBySaleInquiryId(id);
        if (CollUtil.isEmpty(purInquiryIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<BizPurInquirySheet>()
                .set(BizPurInquirySheet::getSheetStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .in(BizPurInquirySheet::getInquiryId, purInquiryIds));
    }

    /**
     * 查看关联单据按钮
     *
     * @param id 销售询价单ID
     * @return 关联单据列表
     */
    public BaseResult<List<BizSaleInquirySheet>> viewRelatedOrder(Long id) {
        BizPurInquirySheet purInquirySheet = getById(id);
        if (Objects.isNull(purInquirySheet)) {
            return BaseResult.ofSuccess();
        }

        List<BizPurInquiryProductSpu> inquiryProductList = inquiryProductService.listByPurInquiryIds(Collections.singletonList(id));
        if (CollUtil.isEmpty(inquiryProductList)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        List<Long> saleInquiryIds = inquiryProductList.stream().map(BizPurInquiryProductSpu::getSaleInquiryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(saleInquiryIds)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        List<BizSaleInquirySheet> saleInquirySheets = saleInquirySheetService.listByIds(saleInquiryIds);
        return BaseResult.ofSuccess(saleInquirySheets);
    }

    @Transactional(rollbackFor = Exception.class)
    public PdInfoSpu productFileCreate(ProductUpsertSimpleVo productVo) {
        return pdInfoService.purInquiryCreateProductFile(productVo);
    }

    public void updateQuotedStatusByPurInquiryIds(List<Long> noQuoted, Integer value) {
        update(new LambdaUpdateWrapper<BizPurInquirySheet>()
                .set(BizPurInquirySheet::getQuotationStatus, value)
                .in(BizPurInquirySheet::getInquiryId, noQuoted));
    }

    public void updatePurInquiryStatusByIds(List<Long> purInquiryIds, Integer value) {
        update(new LambdaUpdateWrapper<BizPurInquirySheet>()
                .set(BizPurInquirySheet::getSheetStatus, value)
                .in(BizPurInquirySheet::getInquiryId, purInquiryIds));
    }
}
