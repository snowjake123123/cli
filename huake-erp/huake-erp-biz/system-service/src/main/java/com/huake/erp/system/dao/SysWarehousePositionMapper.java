package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.vo.req.SysWarehousePositionPageSelVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionDetailRespVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionPageVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓位服务
 *
 * @author heyangyang
 * @since 2022-11-24
 */
@Mapper
public interface SysWarehousePositionMapper extends JhBaseMapper<SysWarehousePosition> {

    /**
     * 更新仓位信息
     *
     * @param position 需要更新的数据
     * @param ids      仓位主键集合
     * @return 返回更新数量
     */
    int updateByPrimaryKeySelective(@Param("record") SysWarehousePosition position, @Param("ids") List<Long> ids);

    /**
     * 分页查询仓位数据
     *
     * @param page      仓位分页信息
     * @param pageSelVo 分页查询条件
     * @return 分页的仓位数据
     */
    Page<SysWarehousePositionPageVo> pagewp(IPage<SysWarehousePositionPageVo> page,
                                            @Param("record") SysWarehousePositionPageSelVo pageSelVo);

    Long positionIsRelatedEntry(@Param("positionIds") List<Long> positionIds);

    Long positionIsRelatedOther(@Param("positionIds") List<Long> positionIds);

    int deleteRelateEntryOrder(@Param("positionIds") List<Long> positionIds);

    int deleteRelateOtherOrder(@Param("positionIds") List<Long> positionIds);

    int deleteRelateOtherOutOrder(@Param("positionIds") List<Long> positionIds);

    int deleteRelateTransferInOrder(@Param("positionIds") List<Long> positionIds);

    List<SysWarehousePositionRespVo> selectRespByIds(@Param("posIds") List<Long> posIds);

    List<SysWarehousePositionDetailRespVo> selectDetailRespByIds(@Param("posIds") List<Long> posIds);
}
