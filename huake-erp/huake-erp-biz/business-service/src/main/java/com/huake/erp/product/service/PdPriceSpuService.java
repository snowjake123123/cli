package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdPriceSpuMapper;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.enums.PdPriceTypeEnum;
import com.huake.erp.product.vo.req.PdGuidePriceReqVo;
import com.huake.erp.product.vo.req.PdPriceSpuVo;
import com.huake.erp.product.vo.resp.PdGuidePriceRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 产品指导价信息表(PdPriceSpu)表服务实现类
 *
 * @author kimi
 * @since 2023-02-08
 */
@Service
@Slf4j
public class PdPriceSpuService extends ServiceImpl<PdPriceSpuMapper, PdPriceSpu> {

    @Resource
    private PdPriceSkuService pdPriceSkuService;

    /**
     * 判断产品的指导价类型情况
     *
     * @param pdId 产品id
     * @return true有false没有
     */
    public BaseResult<Boolean> havePricer(Long pdId, Integer priceTypeValue) {
        LambdaQueryWrapper<PdPriceSpu> lqw = new LambdaQueryWrapper<>();
        lqw.eq(PdPriceSpu::getPdId, pdId)
                .eq(PdPriceSpu::getPriceType, PdPriceTypeEnum.getByValue(priceTypeValue));
        List<PdPriceSpu> prices = baseMapper.selectList(lqw);
        if (CollUtil.isNotEmpty(prices)) {
            return BaseResult.ofFail(ProductErrorCode.PD_EXIST_THIS_PRICE_TYPE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 通过ID查询单条数据
     *
     * @param priceId 主键
     * @return 实例对象
     */
    public BaseResult<PdPriceSpu> getPdPriceById(Long priceId) {
        PdPriceSpu pdPrice = baseMapper.getPdPriceById(priceId);
        if (Objects.isNull(pdPrice)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(pdPrice);
    }

    /**
     * 分页查询
     *
     * @return 查询结果
     */

    public BaseResult<List<PdPriceSpu>> getPdPriceListByPdId(Long pdId) {
        return BaseResult.ofSuccess(baseMapper.getPdPriceList(pdId));
    }

    /**
     * 新增数据
     *
     * @param pdPriceSpuVo 实例对象
     * @return 实例对象
     */

    public BaseResult<PdPriceSpu> insert(PdPriceSpuVo pdPriceSpuVo) {
        if (!havePricer(pdPriceSpuVo.getPdId(), PdPriceTypeEnum.getByPriceType(pdPriceSpuVo.getPriceType())).isSuccess()) {
            return BaseResult.ofFail(ProductErrorCode.PD_EXIST_THIS_PRICE_TYPE);
        }
        PdPriceSpu pdSpuPrice = new PdPriceSpu();
        BeanUtil.copyProperties(pdPriceSpuVo, pdSpuPrice);
        pdSpuPrice.setPriceId(IdWorker.getId());
        baseMapper.insert(pdSpuPrice);
        return BaseResult.ofSuccess(pdSpuPrice);
    }

    /**
     * 修改数据
     *
     * @param pdPriceSpuVo 实例对象
     * @return 实例对象
     */

    public BaseResult<PdPriceSpu> update(PdPriceSpuVo pdPriceSpuVo) {
        PdPriceSpu pdSpuPriceTemp = getById(pdPriceSpuVo.getPriceId());
        PdPriceSpu pdSpuPrice = pdSpuPriceTemp == null ? new PdPriceSpu() : pdSpuPriceTemp;
        BeanUtil.copyProperties(pdPriceSpuVo, pdSpuPrice);
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        if (pdSpuPriceTemp == null) {
            pdSpuPrice.setPriceId(IdWorker.getId());
            pdSpuPrice.setTenantId(loginUser.getTenantId());
            pdSpuPrice.setCreateBy(loginUser.getUserId());
            pdSpuPrice.setCreateTime(new Date());
            baseMapper.insert(pdSpuPrice);
        } else {
            pdSpuPrice.setUpdateBy(loginUser.getUserId());
            pdSpuPrice.setUpdateTime(new Date());
            baseMapper.updateById(pdSpuPrice);
        }
        return BaseResult.ofSuccess(pdSpuPrice);
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */

    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaQueryWrapper<PdPriceSpu> lqw = new LambdaQueryWrapper<PdPriceSpu>()
                .in(CollUtil.isNotEmpty(idList), PdPriceSpu::getPriceId, idList);
        int delete = baseMapper.delete(lqw);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 供货商
     * @param pdId        pdId
     */
    public void saveAll(Long pdId, List<PdPriceSpuVo> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        List<PdPriceSpu> pdPriceSpu = CollUtil.trans(insertDatas, c -> {
            PdPriceSpu pdSpuPrice = new PdPriceSpu();
            BeanUtil.copyProperties(c, pdSpuPrice);
            pdSpuPrice.setPdId(pdId);
            pdSpuPrice.setPriceId(IdWorker.getId());
            pdSpuPrice.setTenantId(loginUser.getTenantId());
            pdSpuPrice.setCreateBy(loginUser.getUserId());
            pdSpuPrice.setCreateTime(new Date());
            return pdSpuPrice;
        }).stream().collect(Collectors.toList());
        baseMapper.insertBatch(pdPriceSpu);

    }

    /**
     * 批量新增数据
     */
    public void saveAll(List<PdPriceSpu> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        insertDatas.forEach(pdPrice -> {
            pdPrice.setPriceId(IdWorker.getId());
            pdPrice.setTenantId(loginUser.getTenantId());
            pdPrice.setCreateBy(loginUser.getUserId());
            pdPrice.setCreateTime(new Date());
        });
        baseMapper.insertBatch(insertDatas);

    }

    /**
     * 批量修改
     *
     * @param datas 联系人集合
     * @param pdId  pdId
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBatch(Long pdId, @Validated List<PdPriceSpuVo> datas) {
        List<PdPriceSpu> oldDatas = baseMapper.getPdPriceList(pdId);
        List<Long> upIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(datas)) {
            Set<String> priceTypes = datas.stream().map(PdPriceSpuVo::getPriceType).collect(Collectors.toSet());
            if (priceTypes.size() < datas.size()) {
                throw new ServiceException(ProductErrorCode.PRICE_TYPE_ONLY_ONE);
            }

            // 存在重复数据的情况下 先删除重复类型的指导价 在新增
            if (Objects.nonNull(pdId)) {
                List<PdPriceSpu> dbDatas = baseMapper.getPdPriceList(pdId);
                // 删除的历史数据
                List<Long> deleteBatch = Lists.newArrayList();
                for (PdPriceSpu oldData : dbDatas) {
                    for (PdPriceSpuVo pdPriceSpuVo : datas) {
                        // 类型相同 主键id不同
                        if (Objects.equals(oldData.getPriceType(), pdPriceSpuVo.getPriceType()) &&
                                !Objects.equals(oldData.getPriceId(), pdPriceSpuVo.getPriceId())) {
                            deleteBatch.add(oldData.getPriceId());
                        }
                    }
                }
                if (CollUtil.isNotEmpty(deleteBatch)) {
                    delete(deleteBatch);
                }
            }

            // 批量新增的数据
            List<PdPriceSpuVo> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getPriceId())
                            || Objects.equals(d.getPriceId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveAll(pdId, insertDatas);
            }

            // 批量更新的数据
            List<PdPriceSpuVo> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getPriceId())
                            && !Objects.equals(d.getPriceId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    update(u);
                    upIds.add(u.getPriceId());
                });
            }
        }
        deleteDatas(oldDatas, upIds);
    }

    private void deleteDatas(List<PdPriceSpu> oldDatas, List<Long> updIds) {
        // 存在需要操作的数据
        if (CollUtil.isNotEmpty(oldDatas)) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldDatas.stream().map(PdPriceSpu::getPriceId).filter(o -> !updIds.contains(o)).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                delete(removeIds);
            }
        }
    }

    /**
     * 数据校验
     *
     * @param priceList 价格列表
     * @return 是否有误
     * <p>
     * 1。 价格批量类型不能重复
     * 2. 价格范围不能重叠
     */
    public BaseResult<Object> checkPrice(List<PdPriceSpuVo> priceList) {
        // 判断价格批量类型是否重复
        Set<String> priceTypes = priceList.stream().map(PdPriceSpuVo::getPriceType).collect(Collectors.toSet());
        if (priceTypes.size() < priceList.size()) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_ONLY_ONE);
        }

        // 最小数量和最大数量不能同时为空 直接返回
        if (priceList.stream().allMatch(p -> StringUtils.isBlank(p.getMinCount()) && StringUtils.isBlank(p.getMaxCount()))) {
            return null;
        }

        // 判断最小数量和最大数量中 每个为空的只能为一个
        long count = priceList.stream().map(PdPriceSpuVo::getMinCount).filter(StringUtils::isBlank).count();
        if (count > NumberConstants.LONG_ONE) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
        }

        count = priceList.stream().map(PdPriceSpuVo::getMaxCount).filter(StringUtils::isBlank).count();
        if (count > NumberConstants.LONG_ONE) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
        }


        // 判断价格区间范围
        for (int i = 0; i < priceList.size(); i++) {
            PdPriceSpuVo price = priceList.get(i);
            if (StringUtils.isNotBlank(price.getMinCount()) && StringUtils.isNotBlank(price.getMaxCount())
                    && convertBigdecimal(price.getMinCount()).compareTo(convertBigdecimal(price.getMaxCount())) >= NumberConstants.ZERO) {
                return BaseResult.ofFail(ProductErrorCode.PRICE_TYPE_PRICE_MIN_CANNOT_GREATER_MAX);
            }
            for (int i1 = i + 1; i1 < priceList.size(); i1++) {
                PdPriceSpuVo priceTmp = priceList.get(i1);
                if (checkPriceInterval(price.getMinCount(), priceTmp.getMinCount(), priceTmp.getMaxCount())) {
                    return BaseResult.ofFail(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
                }
                if (checkPriceInterval(price.getMaxCount(), priceTmp.getMinCount(), priceTmp.getMaxCount())) {
                    return BaseResult.ofFail(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
                }
            }
        }
        return null;
    }

    /**
     * 根据价格获取指导价信息 (切换币别重写接口)
     *
     * @param guidePriceReqVo 获取产品指导价信息
     * @return 指导价信息
     * <p>
     * 1、判断指导建是否存在 不存在返回0
     * 2、匹配产品价格(人民币)
     * 3. 转换成对应的币别金额
     */
    public BaseResult<Object> getPdGuidePriceById(PdGuidePriceReqVo guidePriceReqVo) {
        Long pdId = guidePriceReqVo.getPdId();
        List<PdPriceSpu> pdPriceList = baseMapper.getPdPriceList(pdId);
        if (CollUtil.isEmpty(pdPriceList)) {
            return BaseResult.ofSuccess();
        }

        // 获取数量区间的价格
        List<PdPriceSpu> list = pdPriceList.stream().sorted(Comparator.comparing(PdPriceSpu::getMinCount)).toList();
        PdGuidePriceRespVo result = getPrice(list, guidePriceReqVo);
        if (Objects.isNull(result)) {
            return BaseResult.ofSuccess();
        }

        // 指导价为 CNY 固定口径，按目标币别折算（GGXM-2285，随本位币切换语义不变）
        if (ObjectUtil.isNotNull(result.getPurchaseUnitPrice())) {
            BigDecimal purchaseUnitPrice = CurrencyRateConvertUtil
                    .convertCnyToCurrency(guidePriceReqVo.getGetCurrencyName(), result.getPurchaseUnitPrice());
            result.setPurchaseUnitPrice(settingAmountFormat(purchaseUnitPrice));
        }

        if (ObjectUtil.isNotNull(result.getSaleUnitPrice())) {
            BigDecimal saleUnitPrice = CurrencyRateConvertUtil
                    .convertCnyToCurrency(guidePriceReqVo.getGetCurrencyName(), result.getSaleUnitPrice());
            result.setSaleUnitPrice(settingAmountFormat(saleUnitPrice));
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取区间价格数量的指导价信息
     *
     * @param list            指导价列表
     * @param guidePriceReqVo 单据中使用到的数量
     * @return
     */
    private PdGuidePriceRespVo getPrice(List<PdPriceSpu> list, PdGuidePriceReqVo guidePriceReqVo) {
        PdGuidePriceRespVo result = new PdGuidePriceRespVo();
        for (PdPriceSpu pdPrice : list) {
            // 最小区间以及最大区间不为空
            if (StringUtils.isNotBlank(pdPrice.getMinCount()) && StringUtils.isNotBlank(pdPrice.getMaxCount())) {
                if (convertBigdecimal(pdPrice.getMinCount()).compareTo(guidePriceReqVo.getQuantity()) <= 0
                        && convertBigdecimal(pdPrice.getMaxCount()).compareTo(guidePriceReqVo.getQuantity()) >= 0) {
                    BeanUtil.copyProperties(pdPrice, result);
                    return result;
                }
            }

            // 只有最小区间 无最大区间
            if (StringUtils.isBlank(pdPrice.getMaxCount()) && StringUtils.isNotBlank(pdPrice.getMinCount())
                    && convertBigdecimal(pdPrice.getMinCount()).compareTo(guidePriceReqVo.getQuantity()) <= 0) {
                BeanUtil.copyProperties(pdPrice, result);
                return result;
            }
        }
        return null;
    }

    /**
     * 判断是否在区间之内
     *
     * @param count    需要比对的价格
     * @param minCount 区间价格小
     * @param maxCount 区间价格大
     * @return 是否在区间范围之内
     */
    private boolean checkPriceInterval(String count, String minCount, String maxCount) {
        if (StringUtils.isBlank(count)) {
            return false;
        }
        // 区间范围不为空
        if (StringUtils.isNotBlank(minCount) && StringUtils.isNotBlank(maxCount)) {
            // 等值判断
            if (convertBigdecimal(count).compareTo(convertBigdecimal(minCount)) == NumberConstants.ZERO
                    || convertBigdecimal(count).compareTo(convertBigdecimal(maxCount)) == NumberConstants.ZERO) {
                return true;
            }
            // 区间判断
            if (convertBigdecimal(count).compareTo(convertBigdecimal(minCount)) > NumberConstants.ZERO
                    && convertBigdecimal(count).compareTo(convertBigdecimal(maxCount)) < NumberConstants.ZERO) {
                return true;
            }
        }

        // 区间范围大为空
        if (StringUtils.isNotBlank(maxCount)) {
            if (convertBigdecimal(count).compareTo(convertBigdecimal(minCount)) >= NumberConstants.ZERO) {
                return true;
            }
        }
        return false;
    }

    /**
     * 数据转换
     *
     * @param count 数量
     * @return 转换后的金额
     */
    private BigDecimal convertBigdecimal(String count) {
        if (StringUtils.isBlank(count)) {
            throw new ServiceException(ProductErrorCode.E59306);
        }
        return new BigDecimal(count);
    }

    public long selectByPdId(Long pdId) {
        return baseMapper.selectByPdId(pdId);
    }

    public PdGuidePriceRespVo getSupplierSuggestedPrice(@Valid PdGuidePriceReqVo pdGuidePriceReqVo) {
        Long skuPdId = pdGuidePriceReqVo.getSkuPdId();
        if (Objects.isNull(skuPdId)) {
            throw new ServiceException(ProductErrorCode.E59310);
        }
        List<PdPriceSku> skuPriceList = pdPriceSkuService.getSkuPriceList(skuPdId);

        if (CollUtil.isEmpty(skuPriceList)) {
            return null;
        }

        PdGuidePriceRespVo price = getSkuPrice(skuPriceList, pdGuidePriceReqVo);
        if (Objects.isNull(price)) {
            return null;
        }

        if (ObjectUtil.isNotNull(price.getPurchaseUnitPrice())) {
            BigDecimal purchaseUnitPrice = price.getPurchaseUnitPrice();
            if (CharSequenceUtil.isNotBlank(pdGuidePriceReqVo.getGetCurrencyName())) {
                // 价格档案为 CNY 固定口径，按目标币别折算（GGXM-2285）
                purchaseUnitPrice = CurrencyRateConvertUtil
                        .convertCnyToCurrency(pdGuidePriceReqVo.getGetCurrencyName(), price.getPurchaseUnitPrice());
            }
            price.setPurchaseUnitPrice(settingAmountFormat(purchaseUnitPrice));
        }

        if (ObjectUtil.isNotNull(price.getSaleUnitPrice())) {
            BigDecimal saleUnitPrice = price.getSaleUnitPrice();
            if (CharSequenceUtil.isNotBlank(pdGuidePriceReqVo.getGetCurrencyName())) {
                saleUnitPrice = CurrencyRateConvertUtil
                        .convertCnyToCurrency(pdGuidePriceReqVo.getGetCurrencyName(), price.getSaleUnitPrice());
            }
            price.setSaleUnitPrice(settingAmountFormat(saleUnitPrice));
        }

        return price;
    }

    private PdGuidePriceRespVo getSkuPrice(List<PdPriceSku> list, PdGuidePriceReqVo guidePriceReqVo) {
        PdGuidePriceRespVo result = new PdGuidePriceRespVo();
        for (PdPriceSku skuPrice : list) {
            // 最小区间以及最大区间不为空
            if (StringUtils.isNotBlank(skuPrice.getMinCount()) && StringUtils.isNotBlank(skuPrice.getMaxCount())) {
                if (convertBigdecimal(skuPrice.getMinCount()).compareTo(guidePriceReqVo.getQuantity()) <= 0
                        && convertBigdecimal(skuPrice.getMaxCount()).compareTo(guidePriceReqVo.getQuantity()) >= 0) {
                    BeanUtil.copyProperties(skuPrice, result);
                    return result;
                }
            }

            // 只有最小区间 无最大区间
            if (StringUtils.isBlank(skuPrice.getMaxCount()) && StringUtils.isNotBlank(skuPrice.getMinCount())
                    && convertBigdecimal(skuPrice.getMinCount()).compareTo(guidePriceReqVo.getQuantity()) <= 0) {
                BeanUtil.copyProperties(skuPrice, result);
                return result;
            }
        }
        return null;
    }
}
