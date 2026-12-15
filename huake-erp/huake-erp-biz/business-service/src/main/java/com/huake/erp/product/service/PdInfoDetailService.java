package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysHsCodeBatchUpdateVo;
import com.huake.erp.product.dao.PdInfoDetailMapper;
import com.huake.erp.product.entity.PdBaseIndustry;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.vo.req.ProductDetailUpsertVo;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.product.vo.resp.ProductIndustryDownListVo;
import com.huake.erp.product.vo.resp.ProductInfoDetailRespVo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品详细信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Service
public class PdInfoDetailService extends ServiceImpl<PdInfoDetailMapper, PdInfoDetail> {

    @Resource
    private PdBaseIndustryService pdBaseIndustryService;
    @Resource
    private ProductMainIndustryService productMainIndustryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;


    /**
     * 新增产品明细信息
     *
     * @param pdId   产品id
     * @param detail 产品明细
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(Long pdId, ProductDetailUpsertVo detail, List<BizFileReq> fileReq) {
        PdInfoDetail insert = new PdInfoDetail();
        BeanUtil.copyProperties(detail, insert);
        insert.setPdId(pdId);
        insert.setTenantId(SecurityUtil.getUser().getTenantId());
        save(insert);

        // 增加行业分类信息
        pdBaseIndustryService.insert(pdId, detail.getIndustryIds());

        // 设置产品的主图
        pdImgAlbumRelationService.uploadAndSetMainImg(pdId, detail.getFileId(), fileReq);
    }

    /**
     * 更新产品信息
     *
     * @param pdId   产品id
     * @param detail 需要更新的产品明细信息
     */
    public void edit(Long pdId, ProductDetailUpsertVo detail, List<BizFileReq> fileReq) {
        PdInfoDetail update = new PdInfoDetail();
        BeanUtil.copyProperties(detail, update);
        update.setPdId(pdId);
        updateById(update);

        // 修改主营行业信息
        pdBaseIndustryService.edit(pdId, detail.getIndustryIds());

        // 设置产品的主图
        pdImgAlbumRelationService.uploadAndSetMainImg(pdId, detail.getFileId(), fileReq);
    }

    /**
     * 根据产品id获取详细信息id
     *
     * @param pdId 产品id
     * @return 产品详情
     */
    public ProductInfoDetailRespVo getDetailByPdId(Long pdId) {
        PdInfoDetail detail = getById(pdId);
        if (null == detail) {
            return null;
        }
        ProductInfoDetailRespVo result = new ProductInfoDetailRespVo();
        BeanUtil.copyProperties(detail, result);

        // 设置主营行业信息
        List<PdBaseIndustry> industryList = pdBaseIndustryService.getIndustryIdByPdId(pdId);
        List<Long> industryIds = industryList.stream().map(PdBaseIndustry::getIndustryId)
                .filter(industryId -> !Objects.equals(industryId, NumberConstants.LONG_ZERO))
                .toList();
        Map<Long, ProductMainIndustry> industryMap = Maps.newHashMap();
        if (CollUtil.isNotEmpty(industryIds)) {
            List<ProductMainIndustry> productMainIndustryList = productMainIndustryService.listByIds(industryIds);
            industryMap.putAll(productMainIndustryList.stream().collect(Collectors.toMap(ProductMainIndustry::getIndustryId, Function.identity())));
        }

        for (PdBaseIndustry pdBaseIndustry : industryList) {
            if (Objects.equals(pdBaseIndustry.getIndustryId(), NumberConstants.LONG_ZERO)) {
                result.addIndustrys(null);
                continue;
            }
            result.addIndustrys(industryMap.containsKey(pdBaseIndustry.getIndustryId())
                    ? BeanUtil.copyProperties(industryMap.get(pdBaseIndustry.getIndustryId()), ProductIndustryDownListVo.class) : null);
        }
        return result;
    }

    /**
     * 根据产品id列表获取对应的税额
     *
     * @param pdIds 产品ids
     * @return 产品id与税额的对应关系
     */
    public Map<Long, BigDecimal> getTaxMap(List<Long> pdIds) {
        List<PdInfoDetail> details = baseMapper.selectList(new LambdaQueryWrapper<PdInfoDetail>()
                .in(PdInfoDetail::getPdId, pdIds));
        return details.stream().collect(HashMap::new, (map, item) -> map.put(item.getPdId(),
                ObjectUtil.isNotNull(item.getValueAddedTax())
                        ? item.getValueAddedTax().divide(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED),
                        NumberConstants.SEVEN, RoundingMode.DOWN) : null), HashMap::putAll);
    }

    public PdInfoDetail selectById(Long pdId) {
        return baseMapper.getById(pdId);
    }


    /**
     * 反射调用 批量修改产品海关信息
     */
    @ReflectionMethod
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public void batchUpdateHsCode(SysHsCodeBatchUpdateVo updateVo) {
        List<Long> hsIds = updateVo.getHsIds();
        // 查询海关编码关联的产品信息
        List<PdInfoDetail> pdInfoDetails = getPdInfoDetailByHsIds(hsIds);
        if (CollUtil.isEmpty(pdInfoDetails)) {
            return;
        }
        PdInfoDetail pdInfoDetail = new PdInfoDetail();
        if (CharSequenceUtil.isNotBlank(updateVo.getHsCode())) {
            pdInfoDetail.setCustomsCode(updateVo.getHsCode());
        }
        if (CharSequenceUtil.isNotBlank(updateVo.getHsEnName())) {
            pdInfoDetail.setCustomsEnName(updateVo.getHsEnName());
        }
        if (CharSequenceUtil.isNotBlank(updateVo.getCustomsUnitName())) {
            pdInfoDetail.setCustomsUnitName(updateVo.getCustomsUnitName());
        }
        if (CharSequenceUtil.isNotBlank(updateVo.getHsValueAddedTax())) {
            pdInfoDetail.setValueAddedTax(new BigDecimal(updateVo.getHsValueAddedTax()));
        }
        if (CharSequenceUtil.isNotBlank(updateVo.getExportTaxRebateRate())) {
            pdInfoDetail.setTaxRefundRate(new BigDecimal(updateVo.getExportTaxRebateRate()));
        }
        List<Long> pdIds = pdInfoDetails.stream().map(PdInfoDetail::getPdId).collect(Collectors.toList());
        // 批量修改产品海关信息
        baseMapper.batchUpdateHsCode(pdInfoDetail, pdIds);
    }


    /**
     * 消息提醒关联了海关编码要过期的产品创建人
     *
     * @param hsIds 海关编码ids
     */
    @ReflectionMethod
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public void pushExpireMsg(List<Long> hsIds) {
        List<PdInfoDetail> pdInfoDetails = getPdInfoDetailByHsIds(hsIds);
        if (CollUtil.isEmpty(pdInfoDetails)) {
            return;
        }
        List<Long> pdIds = pdInfoDetails.stream().map(PdInfoDetail::getPdId).collect(Collectors.toList());
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getProductListByPdIds(pdIds);
        for (PdInfoSpu pdInfoSpu : pdInfoSpus) {
            Object[] contentParams = {pdInfoSpu.getPdCnName(), pdInfoSpu.getPdCode()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(pdInfoSpu.getCreateBy()), pdInfoSpu.getTenantId(), pdInfoSpu.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(pdInfoSpu.getPdId(), BizSourceBillTypeEnum.PRODUCT_ARCHIVES, pdInfoSpu.getPdCode(), pdInfoSpu.getCreateBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PRODUCT_HS_CODE_EXPIRE_MSG, pushParam);
        }
    }


    /**
     * 通过海关编码ID查询产品详情
     *
     * @param hsIds 海关编码ids
     * @return #{@link PdInfoDetail}
     */
    public List<PdInfoDetail> getPdInfoDetailByHsIds(List<Long> hsIds) {
        if (CollUtil.isEmpty(hsIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getPdInfoDetailByHsIds(hsIds);
    }


    /**
     * 查询产品海关信息
     *
     * @param pdId 产品ID
     * @return 海关信息
     */
    public PdHsInfoVo getPdHsInfo(Long pdId) {
        return baseMapper.getPdHsInfo(pdId);
    }

    /**
     * 查询产品海关信息
     *
     * @param pdIds 产品ID
     * @return 海关信息
     */
    public Map<Long, PdHsInfoVo> getPdHsInfoMap(List<Long> pdIds) {
        List<PdHsInfoVo> pdHsInfoList = baseMapper.getPdHsInfoList(pdIds);
        return pdHsInfoList.stream().collect(Collectors.toMap(PdHsInfoVo::getPdId, Function.identity()));
    }

    public List<PdInfoDetail> getPdInfoDetailByPdIds(List<Long> pdIds) {
        return baseMapper.getPdInfoDetailByPdIds(pdIds);
    }


}
