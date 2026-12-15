package com.huake.erp.ad.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.ad.dao.BizAdChannelMapper;
import com.huake.erp.ad.dao.BizAdChannelShopMapper;
import com.huake.erp.ad.entity.BizAdChannel;
import com.huake.erp.ad.entity.BizAdChannelShop;
import com.huake.erp.ad.vo.req.AdChannelShopSaveReqVo;
import com.huake.erp.ad.vo.resp.AdChannelShopPageVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import cn.hutool.core.util.StrUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 广告渠道店铺配置 Service
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Service
public class BizAdChannelShopService extends ServiceImpl<BizAdChannelShopMapper, BizAdChannelShop> {

    @Resource
    private BizAdChannelMapper channelMapper;

    /**
     * 渠道店铺配置列表（按渠道/来源方式筛选，供配置弹窗使用）
     * <p>组织隔离：仅查询当前登录组织的配置。</p>
     *
     * @param channelId       渠道ID（可空）
     * @param channelNameList 渠道名称漏斗（可空）
     * @param sourceWayList   来源方式漏斗（可空）
     * @return 配置列表
     */
    public BaseResult<List<AdChannelShopPageVo>> listChannelShop(Long channelId, List<String> channelNameList, List<String> sourceWayList) {
        LambdaQueryWrapper<BizAdChannelShop> wrapper = new LambdaQueryWrapper<BizAdChannelShop>()
                .eq(BizAdChannelShop::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .eq(Objects.nonNull(channelId), BizAdChannelShop::getChannelId, channelId)
                .in(channelNameList != null && !channelNameList.isEmpty(), BizAdChannelShop::getChannelName, channelNameList)
                .in(sourceWayList != null && !sourceWayList.isEmpty(), BizAdChannelShop::getSourceWay, sourceWayList)
                .orderByAsc(BizAdChannelShop::getSortOrder)
                .orderByDesc(BizAdChannelShop::getStatus)
                .orderByDesc(BizAdChannelShop::getShopId);
        List<AdChannelShopPageVo> voList = baseMapper.selectList(wrapper).stream()
                .map(this::toVo)
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(voList);
    }

    /**
     * 渠道店铺漏斗：查询去重的渠道名称或来源方式
     * <p>组织隔离：仅统计当前登录组织的配置。</p>
     *
     * @param fieldType channelName-渠道名称，sourceWay-来源方式
     * @param keyword   关键字
     * @return 去重值列表（name + value）
     */
    public BaseResult<List<AdFunnelOptionVo>> listShopFunnel(String fieldType, String keyword) {
        LambdaQueryWrapper<BizAdChannelShop> wrapper = new LambdaQueryWrapper<BizAdChannelShop>()
                .eq(BizAdChannelShop::getOrgId, SecurityUtil.getSimpleUser().getOrgId());
        if ("sourceWay".equals(fieldType)) {
            wrapper.isNotNull(BizAdChannelShop::getSourceWay).ne(BizAdChannelShop::getSourceWay, "")
                    .like(keyword != null && !keyword.isEmpty(), BizAdChannelShop::getSourceWay, keyword);
        } else {
            wrapper.isNotNull(BizAdChannelShop::getChannelName).ne(BizAdChannelShop::getChannelName, "")
                    .like(keyword != null && !keyword.isEmpty(), BizAdChannelShop::getChannelName, keyword);
        }
        java.util.List<AdFunnelOptionVo> list = baseMapper.selectList(wrapper).stream()
                .map(e -> "sourceWay".equals(fieldType) ? e.getSourceWay() : e.getChannelName())
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .limit(100)
                .map(v -> {
                    AdFunnelOptionVo vo = new AdFunnelOptionVo();
                    vo.setName(v);
                    vo.setValue(v);
                    return vo;
                })
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(list);
    }

    /**
     * 按渠道名称查询启用的店铺选项（供申请单店铺下拉级联使用）
     * 投放渠道取自客户来源辅助资料的来源渠道（sourceName），店铺配置按 channel_name 匹配
     * <p>组织隔离：仅查询当前登录组织的配置。</p>
     *
     * @param channelName 渠道名称（客户来源的 sourceName）
     * @return 启用状态的店铺选项
     */
    public BaseResult<List<AdChannelShopPageVo>> listShopOption(String channelName) {
        if (channelName == null || channelName.isEmpty()) {
            return BaseResult.ofSuccess(java.util.Collections.emptyList());
        }
        LambdaQueryWrapper<BizAdChannelShop> wrapper = new LambdaQueryWrapper<BizAdChannelShop>()
                .eq(BizAdChannelShop::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .eq(BizAdChannelShop::getChannelName, channelName)
                .eq(BizAdChannelShop::getStatus, 1)
                .orderByAsc(BizAdChannelShop::getSortOrder)
                .orderByDesc(BizAdChannelShop::getShopId);
        List<AdChannelShopPageVo> voList = baseMapper.selectList(wrapper).stream()
                .map(this::toVo)
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(voList);
    }

    /**
     * 新增或更新渠道店铺配置
     * <p>
     * 新增模式（isEdit=false）：shopId 必填；若该编号已存在则报错「店铺编号已存在」，不允许静默覆盖更新已有配置。
     * 编辑模式（isEdit=true）：按 shopId 加载已有配置后更新。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveChannelShop(AdChannelShopSaveReqVo reqVo) {
        // 店铺编号由页面录入，支持字符串/前导0；新增与编辑均必填
        if (StrUtil.isBlank(reqVo.getShopId())) {
            return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_ID_NOT_NULL);
        }
        boolean isEdit = Boolean.TRUE.equals(reqVo.getIsEdit());
        // 组织隔离：配置归属当前登录组织；编辑时校验原配置归属，禁止跨组织修改
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        BizAdChannelShop entity;
        if (isEdit) {
            entity = getById(reqVo.getShopId());
            if (entity == null || !Objects.equals(entity.getOrgId(), orgId)) {
                return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_EXIST);
            }
        } else {
            // 新增：shopId 已存在则提示，不允许更新已有数据
            entity = getById(reqVo.getShopId());
            if (entity != null) {
                return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_EXIST);
            }
            entity = new BizAdChannelShop();
            entity.setShopId(reqVo.getShopId());
            entity.setOrgId(orgId);
        }
        BeanUtils.copyProperties(reqVo, entity);
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        // 冗余渠道编码/名称（仅当传入了 channelId 时才回查 marketing_ad_channel）
        if (JHLongUtil.isNotNullOrZero(reqVo.getChannelId())) {
            BizAdChannel channel = channelMapper.selectById(reqVo.getChannelId());
            if (channel != null) {
                entity.setChannelCode(channel.getChannelCode());
                if (StrUtil.isBlank(reqVo.getChannelName())) {
                    entity.setChannelName(channel.getChannelName());
                }
            }
        }
        if (isEdit) {
            updateById(entity);
        } else {
            save(entity);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除渠道店铺配置（物理删除，不保留历史）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteChannelShop(String shopId) {
        if (StrUtil.isBlank(shopId)) {
            return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_ID_NOT_NULL);
        }
        // 组织隔离：仅允许删除当前登录组织的配置
        if (baseMapper.deletePhysically(shopId, SecurityUtil.getSimpleUser().getOrgId()) <= 0) {
            return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_DELETE_FAIL);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 启用/停用切换
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> toggleStatus(String shopId, Integer status) {
        if (StrUtil.isBlank(shopId)) {
            return BaseResult.ofFail(AdErrorCode.AD_CHANNEL_SHOP_ID_NOT_NULL);
        }
        update(new LambdaUpdateWrapper<BizAdChannelShop>()
                .eq(BizAdChannelShop::getShopId, shopId)
                // 组织隔离：仅允许启停当前登录组织的配置
                .eq(BizAdChannelShop::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .set(BizAdChannelShop::getStatus, status));
        return BaseResult.ofSuccess();
    }

    private AdChannelShopPageVo toVo(BizAdChannelShop e) {
        AdChannelShopPageVo vo = new AdChannelShopPageVo();
        BeanUtils.copyProperties(e, vo);
        return vo;
    }
}
