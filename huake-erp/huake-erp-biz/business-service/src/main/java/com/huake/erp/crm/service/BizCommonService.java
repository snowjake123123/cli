package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.business.vo.req.BizCommonPdIdReqVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.BizCommonMapper;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 业务中心通用service
 *
 * @author heyangyang
 * @since 2023-03-16
 */
@Service
public class BizCommonService {

    @Resource
    private BizCommonMapper bizCommonMapper;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 根据客户id集合获取客户被出口订单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    public Integer countExportOrderCustomer(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return NumberConstants.INTEGER_ZERO;
        }
        return bizCommonMapper.countExportOrderCustomer(customerIds);
    }

    /**
     * 根据客户id集合获取客户被内销订单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    public Integer countDomesticOrderCustomer(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return NumberConstants.INTEGER_ZERO;
        }
        return bizCommonMapper.countDomesticOrderCustomer(customerIds);
    }

    /**
     * 根据客户id集合获取客户被销售询价单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    public Integer countInquiryCustomer(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return NumberConstants.INTEGER_ZERO;
        }
        return bizCommonMapper.countInquiryCustomer(customerIds);
    }

    /**
     * 根据客户id集合获取客户被销售报价单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    public Integer countQuotationCustomer(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return NumberConstants.INTEGER_ZERO;
        }
        return bizCommonMapper.countQuotationCustomer(customerIds);
    }

    /**
     * 校验商品id集合是否合法
     *
     * @param pdSpuIds 商品id集合
     * @return 错误码
     */
    public BaseResult<IResultCode> checkPdSpu(List<Long> pdSpuIds) {
        // 校验商品id集合
        if (CollUtil.isEmpty(pdSpuIds)) {
            return BaseResult.ofSuccess();
        }

        // 校验产品是否存在
        List<PdInfoSpu> pdInfoSpuDataList = pdInfoSpuService.getPdInfoSpuDataList(pdSpuIds);
        String errorPdInfoCodes = pdInfoSpuDataList.stream().filter(pdInfoSpu ->
                        !Objects.equals(ProductTypeEnum.ON_SALE.getType(), pdInfoSpu.getPdType()))
                .map(PdInfoSpu::getPdCode).collect(Collectors.joining(StrPool.COMMA));
        if (StringUtils.isNotBlank(errorPdInfoCodes)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.BIZ_SELECTED_SPU_TAKE_DOWN, errorPdInfoCodes);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取销售订单(执行中、已完成、已关闭)客户所关联的产品id集合
     *
     * @param orderId    销售订单id
     * @param customerId 客户id
     * @param pdIdList   产品id集合
     * @return 产品id集合
     */
    public List<Long> queryProductIdByCustomer(Long orderId, Long customerId, List<Long> pdIdList) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SysParamSetting productRepurchaseCycle = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALE_TYPE_PRODUCT_REPURCHASE_CYCLE.getParamKey(), user.getOrgId());
        //查询当前单据时去除原单据
        Date startData = new Date();
        if (Objects.nonNull(productRepurchaseCycle) && NumberUtil.isNumber(productRepurchaseCycle.getParamValue())) {
            startData = DateUtil.offsetDay(startData, NumberConstants.MINUS_ONE - Integer.parseInt(productRepurchaseCycle.getParamValue()));
        }

        BizCommonPdIdReqVo reqVo = new BizCommonPdIdReqVo(orderId, customerId, pdIdList, startData, user.getOrgId());
        return bizCommonMapper.queryProductIdByCustomer(reqVo);
    }
}
