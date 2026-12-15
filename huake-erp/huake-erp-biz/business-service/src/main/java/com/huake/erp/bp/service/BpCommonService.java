package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpCommonMapper;
import com.huake.erp.bp.vo.req.BpCommonBankAccountReqVo;
import com.huake.erp.bp.vo.req.BpPartnerPageReqVo;
import com.huake.erp.bp.vo.resp.BpCommonRespVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BpPartnerPageVo;
import com.huake.erp.bp.vo.resp.SysBankAccountExtVo;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 业务伙伴公共接口业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-06
 */
@Service
public class BpCommonService {

    @Resource
    private BpCommonMapper commonMapper;
    /**
     * 供货商服务
     */
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    /**
     * 文件上传服务
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private SysBankAccountService bankAccountService;

    /**
     * 查询全部业务伙伴信息
     *
     * @return 全部业务伙伴信息
     */
    public BaseResult<List<BpCommonRespVo>> findAll() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<BpCommonRespVo> commonRespVos = supplierArchivesService.getBaseMapper().findAll(orgId);

        return BaseResult.ofSuccess(commonRespVos);
    }

    /**
     * 资质上传
     *
     * @param fileReq 附件信息
     * @return 是否成功
     */
    public BaseResult<Object> fileHandle(List<BizFileReq> fileReq) {
        return sysFileService.updateFileRelated(fileReq, null) ? BaseResult.ofSuccess() : BaseResult.ofFail(BpErrorCode.BP_CERTIFICATION_UPLOAD_FAIL);
    }

    /**
     * 查询文件信息
     *
     * @param objId   模块id
     * @param objType 模块类型
     * @return 文件信息
     */
    public BaseResult<List<BizFileResp>> listFile(Long objId, Integer objType) {
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjIdAndObjType(objId, objType);
        return BaseResult.ofSuccess(fileRespList);
    }

    public BaseResult<Page<BizFileResp>> pageFile(Long objId, Integer objType, Integer pageNum, Integer pageSize) {
        Page<BizFileResp> fileRespList = fileRelatedSearchService.getPageFullFileByObjIdAndObjType(objId, objType, pageNum, pageSize);
        return BaseResult.ofSuccess(fileRespList);
    }

    /**
     * 联系人银行信息处理
     *
     * @param bankAccountVo 银行信息
     */
    public void contactAndBankVerify(List<SysBankAccountVo> bankAccountVo) {
        // 持久化银行账户
        if (CollUtil.isNotEmpty(bankAccountVo)) {
            Set<String> bankAccountSet = bankAccountVo.stream()
                    .map(SysBankAccountVo::getBankAccount).collect(Collectors.toSet());
            if (bankAccountVo.size() != bankAccountSet.size()) {
                throw new ServiceException(BpErrorCode.BP_BANK_ACCOUNT_REPEAT);
            }
        }
    }

    /**
     * 分类名称和分管人名称的聚合操作
     *
     * @param ids 档案id
     * @return k 档案id v 聚合后的data
     */
    public Map<Long, BpJointNameExtRespVo> joinedCategoryNameAndChargeUserName(List<Long> ids) {
        List<BpJointNameExtRespVo> items =
                commonMapper.getCategoryNameAndChargeUserNameByArchivesIds(ids);
        return items.stream().distinct().collect(Collectors.groupingBy(
                BpJointNameExtRespVo::getId,
                Collectors.collectingAndThen(
                        // 这里使用Set去重
                        Collectors.toSet(),
                        itemSet -> {
                            BpJointNameExtRespVo representative = itemSet.iterator().next();
                            Set<String> categoryNames = itemSet.stream()
                                    .map(BpJointNameExtRespVo::getCategoryNames).filter(CharSequenceUtil::isNotBlank)
                                    .collect(Collectors.toSet());
                            Set<String> chargeUserNames = itemSet.stream()
                                    .map(BpJointNameExtRespVo::getChargeUserNames).filter(CharSequenceUtil::isNotBlank)
                                    .collect(Collectors.toSet());

                            // 将去重后的name用逗号连接起来
                            String joinedCategoryName = String.join(",", categoryNames);
                            String joinedChargeUserName = String.join(",", chargeUserNames);

                            // 创建一个新的实例或者更新代表项的字段
                            representative.setCategoryNames(joinedCategoryName);
                            representative.setChargeUserNames(joinedChargeUserName);
                            return representative;
                        })));
    }


    private final Map<BizSourceBillTypeEnum, IBpIdStrategy> bpIdStrategies = new EnumMap<>(BizSourceBillTypeEnum.class);

    /**
     * 三个依赖只用于捕获策略方法引用，且与本品服务存在间接循环依赖（WmsSettlementBaseService
     * 链路依赖回本服务），构造器注入会打断启动期引用暴露，必须走 @Lazy 延迟代理。
     *
     * @param purchaseOrderService    采购订单服务
     * @param wmsSettlementBaseService 结算单服务
     * @param bizOrderTransPlanService 订单运输计划服务
     */
    public BpCommonService(@Lazy BizPurchaseOrderService purchaseOrderService,
                           @Lazy WmsSettlementBaseService wmsSettlementBaseService,
                           @Lazy BizOrderTransPlanService bizOrderTransPlanService) {
        bpIdStrategies.put(BizSourceBillTypeEnum.PURCHASE_ORDER, purchaseOrderService::getBpIdByOrderId);
        bpIdStrategies.put(BizSourceBillTypeEnum.WMS_SETTLEMENT, wmsSettlementBaseService::getBpIdByOrderId);
        bpIdStrategies.put(BizSourceBillTypeEnum.WMS_INVOICE_SHEET, bizOrderTransPlanService::getBpIdByOrderId);
        // 广告申请单：前端已解析出服务商 dealingsId 并直接作为 moduleId 传入，原样返回即可用于过滤 sys_bank_account
        bpIdStrategies.put(BizSourceBillTypeEnum.AD_APPLY, dealingsId -> new DownListVo(dealingsId, null));
    }

    /**
     * 付款申请单查询银行账户列表
     *
     * @param reqVo 查询条件
     * @return 银行账户列表
     */
    public SysBankAccountExtVo paymentBillCheckListOfBank(BpCommonBankAccountReqVo reqVo) {
        Page<SysBankAccount> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        SysBankAccountExtVo extVo = new SysBankAccountExtVo();
        // 判断是否有源单
        if (Objects.equals(BizSourceBillTypeEnum.NONE.getValue(), reqVo.getSourceBillType())) {
            // 无源单查询业务伙伴所有银行账户
            page = bankAccountService.paymentBillCheckListOfBank(page,
                    List.of(ModuleConstants.SUPPLIER, ModuleConstants.CARRIER, ModuleConstants.DEALING_COMPANY),
                    user.getOrgId(), reqVo.getKeyword());
        } else {
            // 有源单，根据源单id进行查询
            if (Objects.isNull(reqVo.getModuleId())) {
                throw new ServiceException(BpErrorCode.E40031);
            }

            DownListVo bpInfo = getBpId(reqVo);
            if (Objects.nonNull(bpInfo)) {
                page = bankAccountService.paymentBillCheckListOfBank(page, bpInfo.getId(),
                        user.getOrgId(), reqVo.getKeyword());
                extVo.setBpName(bpInfo.getValue());
            }
        }
        extVo.setPage(page);
        return extVo;
    }

    private DownListVo getBpId(BpCommonBankAccountReqVo reqVo) {
        BizSourceBillTypeEnum sourceBillType = BizSourceBillTypeEnum.getByValue(reqVo.getSourceBillType());
        IBpIdStrategy strategy = bpIdStrategies.get(sourceBillType);
        if (Objects.nonNull(strategy)) {
            return strategy.getBpId(reqVo.getModuleId());
        }
        return null;
    }

    /**
     * 分页查询业务伙伴
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    public Page<BpPartnerPageVo> findPartnerPage(BpPartnerPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        return commonMapper.findPartnerPage(
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
    }
}
