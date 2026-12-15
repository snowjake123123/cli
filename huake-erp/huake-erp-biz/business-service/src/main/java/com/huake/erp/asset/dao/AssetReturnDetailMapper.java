package com.huake.erp.asset.dao;

import com.huake.erp.asset.entity.AssetReturnDetail;
import com.huake.erp.base.mapper.JhBaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 资产归还明细 Mapper 接口
 * <p>
 * 回写标记（幂等键）与领用单归还状态重算都用条件更新/普通查询在 Service 侧完成，本接口不需要自定义 SQL。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Mapper
public interface AssetReturnDetailMapper extends JhBaseMapper<AssetReturnDetail> {

}
