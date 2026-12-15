package com.huake.erp.ad.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.ad.entity.BizAdChannelShop;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 广告渠道店铺配置 Mapper
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Mapper
public interface BizAdChannelShopMapper extends BaseMapper<BizAdChannelShop> {

    /**
     * 物理删除店铺配置（配置删除不保留历史，删除后同 shopId 可重新新增）
     * 不走 @TableLogic 逻辑删除，避免 delete_flag=1 记录占用主键导致重新保存报「主键重复」
     * 组织隔离：按 shopId + orgId 删除，禁止跨组织删除。
     *
     * @param shopId 店铺编号
     * @param orgId  组织ID
     * @return 删除行数
     */
    @Delete("DELETE FROM marketing_ad_channel_shop WHERE shop_id = #{shopId} AND org_id = #{orgId}")
    int deletePhysically(@Param("shopId") String shopId, @Param("orgId") Long orgId);
}
