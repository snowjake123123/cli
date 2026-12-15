package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsExpress;
import com.huake.erp.wms.vo.search.WmsExpressTransSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 快递信息表(WmsExpress)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-30
 */
@Mapper
public interface WmsExpressMapper extends BaseMapper<WmsExpress> {

    /**
     * 通过ID查询单条数据
     *
     * @param expressId 主键
     * @return 实例对象
     */
    WmsExpress queryById(Long expressId);


    /**
     * 查询分页数据
     *
     * @param wmsExpress 查询条件
     * @return 对象列表
     */
    List<WmsExpress> getList(WmsExpress wmsExpress);

    /**
     * 查询所有的承运商
     *
     * @return #{@link DownListVo}
     */
    @DataScope(tableAlias = "wet", tableColumn = "create_by")
    Set<DownListVo> getAllCarrier(@Param("condition") WmsExpressTransSearchVo transSearchVo);

}

