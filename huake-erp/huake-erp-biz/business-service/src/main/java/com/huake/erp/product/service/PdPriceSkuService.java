package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdPriceSkuMapper;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.enums.PdPriceTypeEnum;
import com.huake.erp.product.vo.req.PdPriceSkuVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品指导价信息表(PdPriceSku)表服务实现类
 *
 * @author kimi
 * @since 2023-02-08
 */
@Service
@Slf4j
public class PdPriceSkuService extends ServiceImpl<PdPriceSkuMapper, PdPriceSku> {
    /**
     * 判断产品的指导价类型情况
     *
     * @param pdId 产品id
     * @return true有false没有
     */
    public BaseResult<Boolean> havePricer(Long pdId, Integer priceTypeValue) {
        LambdaQueryWrapper<PdPriceSku> lqw = new LambdaQueryWrapper<>();
        lqw.eq(PdPriceSku::getSkuPdId, pdId)
                .eq(PdPriceSku::getPriceType, PdPriceTypeEnum.getByValue(priceTypeValue));
        List<PdPriceSku> prices = baseMapper.selectList(lqw);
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
    public BaseResult<PdPriceSku> getPdPriceById(Long priceId) {
        PdPriceSku pdPrice = baseMapper.getPdPriceById(priceId);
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

    public BaseResult<List<PdPriceSku>> getPdPriceListByPdId(Long skuPdId) {
        return BaseResult.ofSuccess(baseMapper.getPdPriceList(CollUtil.toList(skuPdId)));
    }

    public List<PdPriceSku> getSkuPriceList(Long skuPdId) {
        return baseMapper.getPdPriceList(CollUtil.toList(skuPdId));
    }

    public Map<Long, List<PdPriceSku>> getSkuPriceListBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return new HashMap<>();
        }
        List<PdPriceSku> pdPriceList = baseMapper.getPdPriceList(skuPdIds);
        if (CollUtil.isEmpty(pdPriceList)) {
            return new HashMap<>();
        }
        return pdPriceList.stream().collect(Collectors.groupingBy(PdPriceSku::getSkuPdId));
    }

    /**
     * 新增数据
     *
     * @param pdPriceSkuVo 实例对象
     * @return 实例对象
     */

    public BaseResult<PdPriceSku> insert(PdPriceSkuVo pdPriceSkuVo) {
        if (!havePricer(pdPriceSkuVo.getSkuPdId(), PdPriceTypeEnum.getByPriceType(pdPriceSkuVo.getPriceType())).isSuccess()) {
            return BaseResult.ofFail(ProductErrorCode.PD_EXIST_THIS_PRICE_TYPE);
        }
        PdPriceSku pdSkuPrice = new PdPriceSku();
        BeanUtil.copyProperties(pdPriceSkuVo, pdSkuPrice);
        pdSkuPrice.setSkuPriceId(IdWorker.getId());
        baseMapper.insert(pdSkuPrice);
        return BaseResult.ofSuccess(pdSkuPrice);
    }

    /**
     * 修改数据
     *
     * @param pdPriceSku 实例对象
     * @return 实例对象
     */

    public BaseResult<PdPriceSku> update(PdPriceSku pdPriceSku) {
        PdPriceSku pdSkuPrice = getById(pdPriceSku.getSkuPriceId());
        if (Objects.isNull(pdSkuPrice)) {
            throw new ServiceException(CommonErrorCode.E90106);
        }
        BeanUtil.copyProperties(pdPriceSku, pdSkuPrice);
        baseMapper.updateById(pdSkuPrice);
        return BaseResult.ofSuccess(pdSkuPrice);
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
        LambdaQueryWrapper<PdPriceSku> lqw = new LambdaQueryWrapper<PdPriceSku>()
                .in(CollUtil.isNotEmpty(idList), PdPriceSku::getSkuPriceId, idList);
        int delete = baseMapper.delete(lqw);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 供货商
     * @param skuPdId     skuPdId
     */
    public void saveAll(Long skuPdId, List<PdPriceSku> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        List<PdPriceSku> pdPriceSku = CollUtil.trans(insertDatas, c -> {
            PdPriceSku pdSkuPrice = new PdPriceSku();
            BeanUtil.copyProperties(c, pdSkuPrice);
            pdSkuPrice.setSkuPdId(skuPdId);
            pdSkuPrice.setSkuPriceId(IdWorker.getId());
            pdSkuPrice.setTenantId(loginUser.getTenantId());
            pdSkuPrice.setCreateBy(loginUser.getUserId());
            pdSkuPrice.setCreateTime(new Date());
            return pdSkuPrice;
        }).stream().collect(Collectors.toList());
        baseMapper.insertBatch(pdPriceSku);

    }

    /**
     * 批量新增数据
     */
    public void saveAll(List<PdPriceSku> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        insertDatas.forEach(pdPrice -> {
            pdPrice.setSkuPriceId(IdWorker.getId());
            pdPrice.setTenantId(loginUser.getTenantId());
            pdPrice.setCreateBy(loginUser.getUserId());
            pdPrice.setCreateTime(new Date());
        });
        baseMapper.insertBatch(insertDatas);

    }

    /**
     * 批量修改
     *
     * @param datas   联系人集合
     * @param skuPdId skuPdId
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBatch(Long skuPdId, @Validated List<PdPriceSku> datas) {
        List<PdPriceSku> oldDatas = baseMapper.getPdPriceList(CollUtil.toList(skuPdId));
        List<Long> upIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(datas)) {
            Set<String> priceTypes = datas.stream().map(PdPriceSku::getPriceType).collect(Collectors.toSet());
            if (priceTypes.size() < datas.size()) {
                throw new ServiceException(ProductErrorCode.PRICE_TYPE_ONLY_ONE);
            }

            // 存在重复数据的情况下 先删除重复类型的指导价 在新增
            if (Objects.nonNull(skuPdId)) {
                List<PdPriceSku> dbDatas = baseMapper.getPdPriceList(CollUtil.toList(skuPdId));
                // 删除的历史数据
                List<Long> deleteBatch = Lists.newArrayList();
                for (PdPriceSku oldData : dbDatas) {
                    for (PdPriceSku pdPriceSku : datas) {
                        // 类型相同 主键id不同
                        if (Objects.equals(oldData.getPriceType(), pdPriceSku.getPriceType()) &&
                                !Objects.equals(oldData.getSkuPriceId(), pdPriceSku.getSkuPriceId())) {
                            deleteBatch.add(oldData.getSkuPriceId());
                        }
                    }
                }
                if (CollUtil.isNotEmpty(deleteBatch)) {
                    delete(deleteBatch);
                }
            }

            // 批量新增的数据
            List<PdPriceSku> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getSkuPriceId())
                            || Objects.equals(d.getSkuPriceId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveAll(skuPdId, insertDatas);
            }

            // 批量更新的数据
            List<PdPriceSku> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getSkuPriceId())
                            && !Objects.equals(d.getSkuPriceId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    update(u);
                    upIds.add(u.getSkuPriceId());
                });
            }
        }
        deleteDatas(CollUtil.isNotEmpty(oldDatas), oldDatas, upIds);
    }

    private void deleteDatas(boolean oldExist, List<PdPriceSku> oldDatas, List<Long> updIds) {
        // 存在需要操作的数据
        if (oldExist) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldDatas.stream().map(PdPriceSku::getSkuPriceId).filter(o -> !updIds.contains(o)).toList();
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
    public BaseResult<Object> checkPrice(List<PdPriceSkuVo> priceList) {
        // 判断价格批量类型是否重复
        Set<String> priceTypes = priceList.stream().map(PdPriceSkuVo::getPriceType).collect(Collectors.toSet());
        if (priceTypes.size() < priceList.size()) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_ONLY_ONE);
        }

        // 最小数量和最大数量不能同时为空 直接返回
        if (priceList.stream().allMatch(p -> StringUtils.isBlank(p.getMinCount()) && StringUtils.isBlank(p.getMaxCount()))) {
            return null;
        }

        // 判断最小数量和最大数量中 每个为空的只能为一个
        long count = priceList.stream().map(PdPriceSkuVo::getMinCount).filter(StringUtils::isBlank).count();
        if (count > NumberConstants.LONG_ONE) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
        }

        count = priceList.stream().map(PdPriceSkuVo::getMaxCount).filter(StringUtils::isBlank).count();
        if (count > NumberConstants.LONG_ONE) {
            throw new ServiceException(ProductErrorCode.PRICE_TYPE_QUANTITY_INTERSECTS);
        }


        // 判断价格区间范围
        for (int i = 0; i < priceList.size(); i++) {
            PdPriceSkuVo price = priceList.get(i);
            if (StringUtils.isNotBlank(price.getMinCount()) && StringUtils.isNotBlank(price.getMaxCount())
                    && convertBigdecimal(price.getMinCount()).compareTo(convertBigdecimal(price.getMaxCount())) >= NumberConstants.ZERO) {
                return BaseResult.ofFail(ProductErrorCode.PRICE_TYPE_PRICE_MIN_CANNOT_GREATER_MAX);
            }
            for (int i1 = i + 1; i1 < priceList.size(); i1++) {
                PdPriceSkuVo priceTmp = priceList.get(i1);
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
        log.info(count);
        if (StringUtils.isBlank(count)) {
            throw new ServiceException(ProductErrorCode.E59306);
        }
        return new BigDecimal(count);
    }

    public List<PdPriceSku> getPdPriceListBySkuPdIds(List<Long> skuPdIds) {
        return list(new LambdaQueryWrapper<PdPriceSku>().in(PdPriceSku::getSkuPdId, skuPdIds));
    }
}
